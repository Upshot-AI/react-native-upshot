package com.upshotreactlibrary;

import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReadableArray;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.ReadableMapKeySetIterator;
import com.facebook.react.bridge.WritableArray;
import com.facebook.react.bridge.WritableMap;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Converts between React Native bridge types, org.json and plain Java collections.
 * Everything handed back to JS goes through {@link #toWritable(Object)} so any SDK
 * response shape (JSON strings, JSONObject, Map, List, Bundle) reaches JS as a real object.
 */
final class UpshotConverter {

    private UpshotConverter() {
    }

    /* JS -> native */

    static JSONObject toJson(@Nullable ReadableMap map) {
        JSONObject json = new JSONObject();
        if (map == null) {
            return json;
        }
        ReadableMapKeySetIterator iterator = map.keySetIterator();
        while (iterator.hasNextKey()) {
            String key = iterator.nextKey();
            try {
                switch (map.getType(key)) {
                    case Null:
                        break;
                    case Boolean:
                        json.put(key, map.getBoolean(key));
                        break;
                    case Number:
                        json.put(key, normalizeNumber(map.getDouble(key)));
                        break;
                    case String:
                        json.put(key, map.getString(key));
                        break;
                    case Map:
                        json.put(key, toJson(map.getMap(key)));
                        break;
                    case Array:
                        json.put(key, toJson(map.getArray(key)));
                        break;
                }
            } catch (JSONException e) {
                UpshotModuleImpl.logException(e);
            }
        }
        return json;
    }

    static JSONArray toJson(@Nullable ReadableArray array) {
        JSONArray json = new JSONArray();
        if (array == null) {
            return json;
        }
        for (int i = 0; i < array.size(); i++) {
            switch (array.getType(i)) {
                case Null:
                    json.put(JSONObject.NULL);
                    break;
                case Boolean:
                    json.put(array.getBoolean(i));
                    break;
                case Number:
                    json.put(normalizeNumber(array.getDouble(i)));
                    break;
                case String:
                    json.put(array.getString(i));
                    break;
                case Map:
                    json.put(toJson(array.getMap(i)));
                    break;
                case Array:
                    json.put(toJson(array.getArray(i)));
                    break;
            }
        }
        return json;
    }

    /** JS only has doubles; keep whole numbers integral so the SDK sends 5, not 5.0. */
    static Object normalizeNumber(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
                return (int) value;
            }
            if (value >= Long.MIN_VALUE && value <= Long.MAX_VALUE) {
                return (long) value;
            }
        }
        return value;
    }

    /** Top-level keys become map entries; nested values stay JSONObject / JSONArray. */
    static HashMap<String, Object> toHashMap(JSONObject json) {
        HashMap<String, Object> data = new HashMap<>();
        Iterator<String> keys = json.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = json.opt(key);
            if (key != null && value != null && value != JSONObject.NULL) {
                data.put(key, value);
            }
        }
        return data;
    }

    static HashMap<String, String> toStringHashMap(JSONObject json) {
        HashMap<String, String> data = new HashMap<>();
        Iterator<String> keys = json.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = json.opt(key);
            if (key != null && value != null && value != JSONObject.NULL) {
                data.put(key, String.valueOf(value));
            }
        }
        return data;
    }

    static Bundle toBundle(JSONObject json) {
        Bundle bundle = new Bundle();
        Iterator<String> keys = json.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = json.opt(key);
            if (key == null || value == null || value == JSONObject.NULL) {
                continue;
            }
            if (value instanceof Integer) {
                bundle.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                bundle.putLong(key, (Long) value);
            } else if (value instanceof Double || value instanceof Float) {
                bundle.putFloat(key, ((Number) value).floatValue());
            } else if (value instanceof Boolean) {
                bundle.putBoolean(key, (Boolean) value);
            } else {
                bundle.putString(key, String.valueOf(value));
            }
        }
        return bundle;
    }

    /* native -> JS */

    /**
     * Converts any SDK value into something the bridge can serialise:
     * WritableMap, WritableArray, String, Double, Integer, Boolean or null.
     * JSON strings are parsed into objects/arrays.
     */
    @Nullable
    static Object toWritable(@Nullable Object value) {
        if (value == null || value == JSONObject.NULL) {
            return null;
        }
        if (value instanceof String) {
            Object parsed = parseJson((String) value);
            return parsed instanceof String ? parsed : toWritable(parsed);
        }
        if (value instanceof Boolean) {
            return value;
        }
        if (value instanceof Integer || value instanceof Short || value instanceof Byte) {
            return ((Number) value).intValue();
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof JSONObject) {
            WritableMap map = Arguments.createMap();
            JSONObject json = (JSONObject) value;
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                putValue(map, key, json.opt(key));
            }
            return map;
        }
        if (value instanceof JSONArray) {
            WritableArray array = Arguments.createArray();
            JSONArray json = (JSONArray) value;
            for (int i = 0; i < json.length(); i++) {
                pushValue(array, json.opt(i));
            }
            return array;
        }
        if (value instanceof Map) {
            WritableMap map = Arguments.createMap();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                putValue(map, String.valueOf(entry.getKey()), entry.getValue());
            }
            return map;
        }
        if (value instanceof List) {
            WritableArray array = Arguments.createArray();
            for (Object item : (List<?>) value) {
                pushValue(array, item);
            }
            return array;
        }
        if (value instanceof Bundle) {
            WritableMap map = Arguments.createMap();
            Bundle bundle = (Bundle) value;
            for (String key : bundle.keySet()) {
                putValue(map, key, bundle.get(key));
            }
            return map;
        }
        if (value instanceof Object[]) {
            WritableArray array = Arguments.createArray();
            for (Object item : (Object[]) value) {
                pushValue(array, item);
            }
            return array;
        }
        return String.valueOf(value);
    }

    static WritableMap toWritableMap(@Nullable Object value) {
        Object writable = toWritable(value);
        return writable instanceof WritableMap ? (WritableMap) writable : Arguments.createMap();
    }

    static WritableArray toWritableArray(@Nullable Object value) {
        Object writable = toWritable(value);
        return writable instanceof WritableArray ? (WritableArray) writable : Arguments.createArray();
    }

    private static void putValue(WritableMap map, String key, @Nullable Object value) {
        Object writable = toWritable(value);
        if (writable == null) {
            map.putNull(key);
        } else if (writable instanceof WritableMap) {
            map.putMap(key, (WritableMap) writable);
        } else if (writable instanceof WritableArray) {
            map.putArray(key, (WritableArray) writable);
        } else if (writable instanceof Boolean) {
            map.putBoolean(key, (Boolean) writable);
        } else if (writable instanceof Integer) {
            map.putInt(key, (Integer) writable);
        } else if (writable instanceof Double) {
            map.putDouble(key, (Double) writable);
        } else {
            map.putString(key, String.valueOf(writable));
        }
    }

    private static void pushValue(WritableArray array, @Nullable Object value) {
        Object writable = toWritable(value);
        if (writable == null) {
            array.pushNull();
        } else if (writable instanceof WritableMap) {
            array.pushMap((WritableMap) writable);
        } else if (writable instanceof WritableArray) {
            array.pushArray((WritableArray) writable);
        } else if (writable instanceof Boolean) {
            array.pushBoolean((Boolean) writable);
        } else if (writable instanceof Integer) {
            array.pushInt((Integer) writable);
        } else if (writable instanceof Double) {
            array.pushDouble((Double) writable);
        } else {
            array.pushString(String.valueOf(writable));
        }
    }

    /** Returns a JSONObject / JSONArray when the string is JSON, otherwise the string itself. */
    static Object parseJson(@Nullable String value) {
        if (TextUtils.isEmpty(value)) {
            return value == null ? "" : value;
        }
        String trimmed = value.trim();
        try {
            if (trimmed.startsWith("{")) {
                return new JSONObject(trimmed);
            }
            if (trimmed.startsWith("[")) {
                return new JSONArray(trimmed);
            }
        } catch (JSONException ignored) {
            // Not JSON, hand back the raw string.
        }
        return value;
    }
}
