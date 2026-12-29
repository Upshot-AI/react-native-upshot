package com.upshotreactlibrary;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;

import com.brandkinesis.BKProperties;
import com.brandkinesis.BKUserInfo;
import com.brandkinesis.BrandKinesis;
import com.brandkinesis.activitymanager.BKActivityError;
import com.brandkinesis.activitymanager.BKActivityErrorTypes;
import com.brandkinesis.activitymanager.BKActivityTypes;
import com.brandkinesis.callback.BKActivityCallback;
import com.brandkinesis.callback.BKMessageReadStatusListener;
import com.brandkinesis.pushnotifications.BKNotificationsResponseListener;
import com.brandkinesis.rewards.BKRewardsResponseListener;
import com.brandkinesis.webscreen.BKWebScreenActionListener;
import com.brandkinesis.webscreen.BKWebScreenDismissListener;
import com.brandkinesis.webscreen.BKWebScreenType;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Shared implementation for the old-architecture and New Architecture UpshotModule.
 * Static members are used by the push service, the push-click receiver and the SDK's
 * global callback, which can run before (or without) a React context.
 */
public class UpshotModuleImpl {

    public static final String NAME = "UpshotReact";
    private static final String TAG = "UpshotReact";
    private static final String TECHNOLOGY_ERROR = "E_UPSHOT";
    private static final int MAX_PENDING_PER_EVENT = 20;

    static final String EVENT_AUTH_STATUS = "UpshotAuthStatus";
    static final String EVENT_ACTIVITY_DID_APPEAR = "UpshotActivityDidAppear";
    static final String EVENT_ACTIVITY_DID_DISMISS = "UpshotActivityDidDismiss";
    static final String EVENT_ACTIVITY_SKIP = "UpshotActivitySkip";
    static final String EVENT_ACTIVITY_ERROR = "UpshotActivityError";
    static final String EVENT_DEEP_LINK = "UpshotDeepLink";
    static final String EVENT_CAMPAIGN_DETAILS_LOADED = "UpshotCampaignDetailsLoaded";
    static final String EVENT_PUSH_TOKEN = "UpshotPushToken";
    static final String EVENT_PUSH_PAYLOAD = "UpshotPushPayload";
    static final String EVENT_PUSH_CLICK_INFO = "UpshotOnPushClickInfo";
    static final String EVENT_WEB_SCREEN_DID_APPEAR = "UpshotWebScreenDidAppear";
    static final String EVENT_WEB_SCREEN_DID_DISMISS = "UpshotWebScreenDidDismiss";
    static final String EVENT_WEB_SCREEN_ACTION = "UpshotWebScreenAction";

    @Nullable
    private static volatile ReactApplicationContext reactContext;
    private static final Set<String> observedEvents = new HashSet<>();
    private static final Map<String, List<Object>> pendingEvents = new LinkedHashMap<>();
    @Nullable
    private static volatile Object pushClickPayload;

    private final ReactApplicationContext context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public UpshotModuleImpl(ReactApplicationContext context) {
        this.context = context;
        reactContext = context;
        synchronized (pendingEvents) {
            // A new React context means JS listeners register again.
            observedEvents.clear();
        }
    }

    /* Initialisation */

    public void initializeUpshotUsingOptions(ReadableMap options) {
        if (options == null) {
            return;
        }
        Bundle bundle = UpshotConverter.toBundle(UpshotConverter.toJson(options));
        UpshotLifecycle.get().initUsingOptions(context, context.getCurrentActivity(), bundle);
        fetchTokenFromFirebaseSdk();
    }

    public void initializeUpshot() {
        UpshotLifecycle.get().initUsingConfig(context, context.getCurrentActivity());
        fetchTokenFromFirebaseSdk();
    }

    public void terminate() {
        UpshotLifecycle.get().terminate();
    }

    public void setDispatchInterval(double seconds) {
        BrandKinesis.getBKInstance().setDispatchEventTime((long) (seconds * 1000));
    }

    public void setSessionTimeout(double milliseconds) {
        BrandKinesis.getBKInstance().setSessionTimeout((long) milliseconds);
    }

    public void isAuthenticated(Promise promise) {
        promise.resolve(BrandKinesis.getBKInstance().isBkAuthenticated());
    }

    public void resetData() {
        BrandKinesis.getBKInstance().resetBrandKinesisData(context.getApplicationContext());
    }

    /* Events */

    public void createPageViewEvent(String screenName, Promise promise) {
        try {
            if (TextUtils.isEmpty(screenName)) {
                promise.resolve(null);
                return;
            }
            HashMap<String, Object> pageData = new HashMap<>();
            pageData.put(BrandKinesis.BK_CURRENT_PAGE, screenName);
            promise.resolve(BrandKinesis.getBKInstance().createEvent(BKProperties.BKPageViewEvent.NATIVE, pageData, true));
        } catch (Exception e) {
            logException(e);
            promise.resolve(null);
        }
    }

    public void createCustomEvent(String eventName, ReadableMap payload, boolean isTimed, Promise promise) {
        try {
            if (TextUtils.isEmpty(eventName)) {
                promise.resolve(null);
                return;
            }
            HashMap<String, Object> data = UpshotConverter.toHashMap(UpshotConverter.toJson(payload));
            promise.resolve(BrandKinesis.getBKInstance().createEvent(eventName, data, isTimed));
        } catch (Exception e) {
            logException(e);
            promise.resolve(null);
        }
    }

    public void setValueAndClose(ReadableMap payload, String eventId) {
        if (TextUtils.isEmpty(eventId)) {
            return;
        }
        try {
            BrandKinesis.getBKInstance().closeEvent(eventId, UpshotConverter.toHashMap(UpshotConverter.toJson(payload)));
        } catch (Exception e) {
            logException(e);
        }
    }

    public void closeEventForId(String eventId) {
        if (TextUtils.isEmpty(eventId)) {
            return;
        }
        try {
            BrandKinesis.getBKInstance().closeEvent(eventId);
        } catch (Exception e) {
            logException(e);
        }
    }

    public void dispatchEventsWithTimedEvents(boolean timed, final Promise promise) {
        try {
            final AtomicBoolean settled = new AtomicBoolean(false);
            BrandKinesis.getBKInstance().dispatchNow(context.getApplicationContext(), timed, status -> {
                if (settled.compareAndSet(false, true)) {
                    promise.resolve(status);
                }
            });
        } catch (Exception e) {
            logException(e);
            promise.resolve(false);
        }
    }

    public void createLocationEvent(double latitude, double longitude) {
        try {
            BrandKinesis.getBKInstance().createLocationEvent(latitude, longitude);
        } catch (Exception e) {
            logException(e);
        }
    }

    public void createAttributionEvent(ReadableMap payload, Promise promise) {
        try {
            HashMap<String, String> data = UpshotConverter.toStringHashMap(UpshotConverter.toJson(payload));
            promise.resolve(BrandKinesis.getBKInstance().createAttributionEvent(data));
        } catch (Exception e) {
            logException(e);
            promise.resolve(null);
        }
    }

    /* User profile */

    private static final Map<String, String> PROFILE_KEYS = new HashMap<>();
    private static final Set<String> INT_PROFILE_KEYS = new HashSet<>();

    static {
        PROFILE_KEYS.put("lastName", BKUserInfo.BKUserData.LAST_NAME);
        PROFILE_KEYS.put("middleName", BKUserInfo.BKUserData.MIDDLE_NAME);
        PROFILE_KEYS.put("firstName", BKUserInfo.BKUserData.FIRST_NAME);
        PROFILE_KEYS.put("language", BKUserInfo.BKUserData.LANGUAGE);
        PROFILE_KEYS.put("occupation", BKUserInfo.BKUserData.OCCUPATION);
        PROFILE_KEYS.put("qualification", BKUserInfo.BKUserData.QUALIFICATION);
        PROFILE_KEYS.put("phone", BKUserInfo.BKUserData.PHONE);
        PROFILE_KEYS.put("localeCode", BKUserInfo.BKUserData.LOCALE_CODE);
        PROFILE_KEYS.put("userName", BKUserInfo.BKUserData.USER_NAME);
        PROFILE_KEYS.put("email", BKUserInfo.BKUserData.EMAIL);
        PROFILE_KEYS.put("appuID", BKUserInfo.BKExternalIds.APPUID);
        PROFILE_KEYS.put("facebookID", BKUserInfo.BKExternalIds.FACEBOOK);
        PROFILE_KEYS.put("twitterID", BKUserInfo.BKExternalIds.TWITTER);
        PROFILE_KEYS.put("foursquareID", BKUserInfo.BKExternalIds.FOURSQUARE);
        PROFILE_KEYS.put("linkedinID", BKUserInfo.BKExternalIds.LINKEDIN);
        PROFILE_KEYS.put("googleplusID", BKUserInfo.BKExternalIds.GOOGLEPLUS);
        PROFILE_KEYS.put("enterpriseUID", BKUserInfo.BKExternalIds.ENTERPRISE_UID);
        PROFILE_KEYS.put("advertisingID", BKUserInfo.BKExternalIds.ADVERTISING_ID);
        PROFILE_KEYS.put("instagramID", BKUserInfo.BKExternalIds.INSTAGRAM);
        PROFILE_KEYS.put("pinterest", BKUserInfo.BKExternalIds.PINTEREST);
        PROFILE_KEYS.put("token", BKUserInfo.BKExternalIds.GCM);
        PROFILE_KEYS.put("gender", BKUserInfo.BKUserData.GENDER);
        PROFILE_KEYS.put("maritalStatus", BKUserInfo.BKUserData.MARITAL_STATUS);
        PROFILE_KEYS.put("year", BKUserInfo.BKUserDOBdata.YEAR);
        PROFILE_KEYS.put("month", BKUserInfo.BKUserDOBdata.MONTH);
        PROFILE_KEYS.put("day", BKUserInfo.BKUserDOBdata.DAY);
        PROFILE_KEYS.put("age", BKUserInfo.BKUserData.AGE);
        PROFILE_KEYS.put("email_opt", BKUserInfo.BKUserData.EMAIL_OPT_OUT);
        PROFILE_KEYS.put("push_opt", BKUserInfo.BKUserData.PUSH_OPT_OUT);
        PROFILE_KEYS.put("sms_opt", BKUserInfo.BKUserData.SMS_OPT_OUT);
        PROFILE_KEYS.put("data_opt", BKUserInfo.BKUserData.DATA_OPT_OUT);
        PROFILE_KEYS.put("ip_opt", BKUserInfo.BKUserData.IP_OPT_OUT);
        PROFILE_KEYS.put("processing_opt", BKUserInfo.BKUserData.BK_PROCESSING_OPT);
        PROFILE_KEYS.put("pushOptIn", BKUserInfo.BKUserData.PUSH_OPT_IN);

        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.GENDER);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.MARITAL_STATUS);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserDOBdata.YEAR);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserDOBdata.MONTH);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserDOBdata.DAY);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.AGE);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.EMAIL_OPT_OUT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.PUSH_OPT_OUT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.SMS_OPT_OUT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.DATA_OPT_OUT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.IP_OPT_OUT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.BK_PROCESSING_OPT);
        INT_PROFILE_KEYS.add(BKUserInfo.BKUserData.PUSH_OPT_IN);
    }

    // JS uses the iOS values for "reset" (gender 4, marital status 6); Android uses 0.
    private static final int JS_GENDER_RESET = 4;
    private static final int JS_MARITAL_STATUS_RESET = 6;

    public void setUserProfile(ReadableMap profile, final Promise promise) {
        try {
            JSONObject provided = UpshotConverter.toJson(profile);
            if (provided.length() == 0) {
                promise.resolve(false);
                return;
            }
            BrandKinesis bkInstance = BrandKinesis.getBKInstance();

            if (provided.has("lat") && provided.has("lng")) {
                bkInstance.setLocation(provided.optDouble("lat"), provided.optDouble("lng"));
                provided.remove("lat");
                provided.remove("lng");
            }

            Bundle bundle = new Bundle();
            JSONObject others = new JSONObject();
            Iterator<String> keys = provided.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object value = provided.opt(key);
                if (value == null || value == JSONObject.NULL) {
                    continue;
                }
                String bkKey = PROFILE_KEYS.get(key);
                if (bkKey == null) {
                    others.put(key, value);
                } else if (INT_PROFILE_KEYS.contains(bkKey)) {
                    int intValue = value instanceof Boolean
                            ? ((Boolean) value ? 1 : 0)
                            : provided.optInt(key);
                    if (BKUserInfo.BKUserData.GENDER.equals(bkKey) && intValue == JS_GENDER_RESET) {
                        intValue = BKUserInfo.BKGender.RESET_GENDER;
                    } else if (BKUserInfo.BKUserData.MARITAL_STATUS.equals(bkKey)
                            && intValue == JS_MARITAL_STATUS_RESET) {
                        intValue = BKUserInfo.BKMaritalStatus.RESET_MARITAL_STATUS;
                    }
                    bundle.putInt(bkKey, intValue);
                } else {
                    bundle.putString(bkKey, String.valueOf(value));
                }
            }
            if (others.length() > 0) {
                bundle.putSerializable(BKUserInfo.BKUserData.OTHERS, UpshotConverter.toHashMap(others));
            }

            final AtomicBoolean settled = new AtomicBoolean(false);
            bkInstance.setUserInfoBundle(bundle, uploadSuccess -> {
                if (settled.compareAndSet(false, true)) {
                    promise.resolve(uploadSuccess);
                }
            });
        } catch (Exception e) {
            logException(e);
            promise.resolve(false);
        }
    }

    public void setLocation(double latitude, double longitude, @Nullable String city,
                            @Nullable String state, @Nullable String country) {
        try {
            // The SDK validates the range and pushes the profile once authenticated.
            BrandKinesis.getBKInstance().setLocation(latitude, longitude, city, state, country);
        } catch (Exception e) {
            logException(e);
        }
    }

    public void getUserDetails(Promise promise) {
        try {
            Map<String, Object> details = BrandKinesis.getBKInstance().getUserDetails(new HashSet<>());
            promise.resolve(UpshotConverter.toWritableMap(details));
        } catch (Exception e) {
            logException(e);
            promise.resolve(Arguments.createMap());
        }
    }

    public void getUserId(Promise promise) {
        String userId = BrandKinesis.getBKInstance().getUserId(context.getApplicationContext());
        promise.resolve(userId != null ? userId : "");
    }

    public void getSDKVersion(Promise promise) {
        String version = BrandKinesis.getBKInstance().getSdkVersion();
        promise.resolve(version != null ? version : "");
    }

    public void disableUser(final Promise promise) {
        // Before authentication the SDK ignores the call and never calls back, which would
        // leave the Promise pending forever.
        if (!BrandKinesis.getBKInstance().isBkAuthenticated()) {
            promise.resolve(false);
            return;
        }
        final AtomicBoolean settled = new AtomicBoolean(false);
        BrandKinesis.getBKInstance().disableUser(context.getApplicationContext(), status -> {
            if (settled.compareAndSet(false, true)) {
                promise.resolve(status);
            }
        });
    }

    /* Activities */

    public void showActivityWithType(final double activityType, final String tag) {
        mainHandler.post(() -> {
            BKActivityTypes type = BKActivityTypes.parse((int) activityType);
            if (type == null || type == BKActivityTypes.ACTIVITY_GENERIC) {
                // Types this SDK has no constant for are requested by tag.
                type = BKActivityTypes.ACTIVITY_ANY;
            }
            BrandKinesis.getBKInstance().getActivity(currentContext(), type, tag, activityCallback);
        });
    }

    public void showInteractiveTutorial(final String tag) {
        mainHandler.post(() -> {
            Activity activity = context.getCurrentActivity();
            if (activity == null) {
                onActivityError(new BKActivityError(BKActivityErrorTypes.ACTIVITY_APP_IN_BACKGROUND,
                        "No foreground activity to show the tutorial on",
                        BKActivityTypes.ACTIVITY_TUTORIAL, tag, null));
                return;
            }
            View rootView = activity.getWindow().getDecorView();
            BrandKinesis.getBKInstance().getActivity(rootView, BKActivityTypes.ACTIVITY_ANY, tag, activityCallback);
        });
    }

    public void showActivityWithId(final String activityId) {
        if (TextUtils.isEmpty(activityId)) {
            return;
        }
        mainHandler.post(() -> BrandKinesis.getBKInstance().getActivity(activityId, activityCallback));
    }

    public void removeTutorials() {
        mainHandler.post(() -> BrandKinesis.getBKInstance().removeTutorial(currentContext()));
    }

    public void fetchInboxInfo(final Promise promise) {
        final AtomicBoolean settled = new AtomicBoolean(false);
        BrandKinesis.getBKInstance().fetchInboxInfo(response -> {
            if (settled.compareAndSet(false, true)) {
                promise.resolve(UpshotConverter.toWritableMap(response));
            }
        });
    }

    public void getUserBadges(final Promise promise) {
        final AtomicBoolean settled = new AtomicBoolean(false);
        BrandKinesis.getBKInstance().getBadges(response -> {
            if (settled.compareAndSet(false, true)) {
                promise.resolve(UpshotConverter.toWritableMap(response));
            }
        });
    }

    private final BKActivityCallback activityCallback = new BKActivityCallback() {
        @Override
        public void onActivityError(BKActivityError error) {
            UpshotModuleImpl.onActivityError(error);
        }

        @Override
        public void onActivityCreated(BKActivityTypes type) {
            UpshotModuleImpl.onActivityCreated(type);
        }

        @Override
        public void onActivityDestroyed(BKActivityTypes type) {
            UpshotModuleImpl.onActivityDestroyed(type);
        }

        @Override
        public void onActivitySkipped(BKActivityTypes type) {
            UpshotModuleImpl.onActivitySkipped(type);
        }

        @Override
        public void brandKinesisActivityPerformedActionWithParams(BKActivityTypes type, Map<String, Object> params) {
            UpshotModuleImpl.onDeepLink(type, params);
        }
    };

    /* Web screens */

    private final BKWebScreenActionListener webScreenActionListener = (type, action, payload) -> {
        Map<String, Object> body = new HashMap<>();
        body.put("screen", webScreenName(type));
        body.put("action", action);
        body.put("payload", payload);
        emit(EVENT_WEB_SCREEN_ACTION, body);
    };

    private final BKWebScreenDismissListener webScreenDismissListener = type -> {
        Map<String, Object> body = new HashMap<>();
        body.put("screen", webScreenName(type));
        emit(EVENT_WEB_SCREEN_DID_DISMISS, body);
    };

    public void showUserBadgesScreen() {
        mainHandler.post(() -> BrandKinesis.getBKInstance()
                .showUserBadgesScreen(currentContext(), webScreenActionListener, webScreenDismissListener));
    }

    public void showNotificationListScreen() {
        mainHandler.post(() -> BrandKinesis.getBKInstance()
                .showNotificationListScreen(currentContext(), webScreenActionListener, webScreenDismissListener));
    }

    public void showFunzoneScreen() {
        mainHandler.post(() -> BrandKinesis.getBKInstance()
                .showFunzoneScreen(currentContext(), webScreenActionListener, webScreenDismissListener));
    }

    /* Push */

    public void registerForPush() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        try {
            Activity activity = context.getCurrentActivity();
            if (activity != null && ActivityCompat.checkSelfPermission(activity,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        } catch (Exception e) {
            logException(e);
        }
    }

    public void sendDeviceToken(String token) {
        sendDeviceTokenToUpshot(token);
    }

    public void sendPushDataToUpshot(ReadableMap payload) {
        try {
            BrandKinesis.getBKInstance().handlePushNotification(context.getApplicationContext(),
                    UpshotConverter.toBundle(UpshotConverter.toJson(payload)));
        } catch (Exception e) {
            logException(e);
        }
    }

    public void displayNotification(ReadableMap payload) {
        try {
            Bundle bundle = UpshotConverter.toBundle(UpshotConverter.toJson(payload));
            showUpshotPush(context.getApplicationContext(), bundle);
        } catch (Exception e) {
            logException(e);
        }
    }

    public void getPushClickPayload(Promise promise) {
        Object payload = pushClickPayload;
        pushClickPayload = null;
        promise.resolve(payload == null ? null : UpshotConverter.toWritableMap(payload));
    }

    /**
     * Renders an Upshot push. Shared with {@code UpshotFirebaseMessagingService}.
     * Returns false when the payload is not an Upshot push.
     */
    public static boolean showUpshotPush(Context context, Bundle bundle) {
        if (context == null || bundle == null || !bundle.containsKey("bk")) {
            return false;
        }
        boolean allowForeground = false;
        try {
            String packageName = context.getPackageName();
            ApplicationInfo applicationInfo = context.getPackageManager()
                    .getApplicationInfo(packageName, PackageManager.GET_META_DATA);
            Bundle metaData = applicationInfo.metaData;
            if (metaData != null) {
                String smallIcon = metaData.getString("UpshotPushSmallIcon");
                if (!TextUtils.isEmpty(smallIcon)) {
                    Resources resources = context.getResources();
                    int resourceId = resources.getIdentifier(smallIcon, "drawable", packageName);
                    if (resourceId > 0) {
                        bundle.putInt(BrandKinesis.BK_LOLLIPOP_NOTIFICATION_ICON, resourceId);
                    }
                }
                if (metaData.containsKey("UpshotPushSmallIconColor")) {
                    bundle.putInt(BrandKinesis.BK_LOLLIPOP_NOTIFICATION_ICON_BG_COLOR,
                            metaData.getInt("UpshotPushSmallIconColor"));
                }
                allowForeground = metaData.getBoolean("UpshotAllowForegroundPush", false);
            }
        } catch (PackageManager.NameNotFoundException e) {
            logException(e);
        }
        BrandKinesis.getBKInstance().buildEnhancedPushNotification(context, bundle, allowForeground);
        return true;
    }

    /* Notification list */

    public void getNotificationList(ReadableMap options, final Promise promise) {
        int limit = options.hasKey("limit") ? options.getInt("limit") : 10;
        boolean loadMore = options.hasKey("loadMore") && options.getBoolean("loadMore");
        int fromLastDays = options.hasKey("fromLastDays") ? options.getInt("fromLastDays") : 0;
        String filter = options.hasKey("filter") ? options.getString("filter") : null;
        String search = options.hasKey("search") ? options.getString("search") : null;

        final AtomicBoolean settled = new AtomicBoolean(false);
        BKNotificationsResponseListener listener = new BKNotificationsResponseListener() {
            @Override
            public void notificationsResponse(Object response) {
                if (settled.compareAndSet(false, true)) {
                    promise.resolve(UpshotConverter.toWritableArray(response));
                }
            }

            @Override
            public void onErrorReceived(Object error) {
                if (settled.compareAndSet(false, true)) {
                    promise.reject(TECHNOLOGY_ERROR, String.valueOf(error));
                }
            }
        };
        BrandKinesis.getBKInstance().getNotifications(context.getApplicationContext(), !loadMore, limit,
                fromLastDays, TextUtils.isEmpty(filter) ? null : filter,
                TextUtils.isEmpty(search) ? null : search, listener);
    }

    public void getUnreadNotificationsCount(double inboxType, double fromLastDays, final Promise promise) {
        final AtomicBoolean settled = new AtomicBoolean(false);
        BrandKinesis.getBKInstance().getUnreadNotificationsCount(context.getApplicationContext(),
                (int) inboxType, (int) fromLastDays, count -> {
                    if (settled.compareAndSet(false, true)) {
                        promise.resolve(count);
                    }
                });
    }

    public void updateNotificationReadStatus(String notificationId, final Promise promise) {
        // The SDK only offers a global read-status listener, so serialise the calls.
        synchronized (readStatusQueue) {
            readStatusQueue.add(new Object[]{notificationId, promise});
            if (readStatusQueue.size() == 1) {
                sendNextReadStatus();
            }
        }
    }

    private final List<Object[]> readStatusQueue = new ArrayList<>();

    private void sendNextReadStatus() {
        final Object[] next;
        synchronized (readStatusQueue) {
            if (readStatusQueue.isEmpty()) {
                return;
            }
            next = readStatusQueue.get(0);
        }
        final Promise promise = (Promise) next[1];
        final AtomicBoolean settled = new AtomicBoolean(false);
        final BKMessageReadStatusListener listener = new BKMessageReadStatusListener() {
            @Override
            public void onMessageStatus(boolean status, String message) {
                if (!settled.compareAndSet(false, true)) {
                    return;
                }
                WritableMap result = Arguments.createMap();
                result.putBoolean("status", status);
                result.putString("error", message != null ? message : "");
                promise.resolve(result);
                synchronized (readStatusQueue) {
                    if (!readStatusQueue.isEmpty()) {
                        readStatusQueue.remove(0);
                    }
                }
                sendNextReadStatus();
            }
        };
        BrandKinesis.getBKInstance().setBrandkinesisMessageReadStatusCallback(listener);
        mainHandler.postDelayed(() -> listener.onMessageStatus(false, "Request timed out"), READ_STATUS_TIMEOUT_MS);
        BrandKinesis.getBKInstance().updatePushNotificationReadStatus(context, (String) next[0]);
    }

    private static final long READ_STATUS_TIMEOUT_MS = 20000;

    /* Streaks & rewards */

    public void getStreaksData(Promise promise) {
        // The SDK returns the rules engine's raw payload, {"type", "subtype", "streakData": [...]}.
        // Resolve only the inner array, as iOS does.
        String streaks = BrandKinesis.getBKInstance().getStreakData();
        WritableMap result = Arguments.createMap();
        Object parsed = UpshotConverter.parseJson(TextUtils.isEmpty(streaks) ? "[]" : streaks);
        if (parsed instanceof JSONObject) {
            parsed = ((JSONObject) parsed).opt("streakData");
        }
        Object data = UpshotConverter.toWritable(parsed);
        if (data instanceof com.facebook.react.bridge.WritableArray) {
            result.putArray("streakData", (com.facebook.react.bridge.WritableArray) data);
        } else {
            result.putArray("streakData", Arguments.createArray());
        }
        promise.resolve(result);
    }

    private BKRewardsResponseListener rewardsListener(final Promise promise) {
        final AtomicBoolean settled = new AtomicBoolean(false);
        return new BKRewardsResponseListener() {
            @Override
            public void rewardsResponse(Object response) {
                if (settled.compareAndSet(false, true)) {
                    promise.resolve(UpshotConverter.toWritableMap(response));
                }
            }

            @Override
            public void onErrorReceived(Object error) {
                if (settled.compareAndSet(false, true)) {
                    promise.reject(TECHNOLOGY_ERROR, String.valueOf(error));
                }
            }
        };
    }

    public void getRewardsList(Promise promise) {
        BrandKinesis.getBKInstance().getRewardsStatusWithCompletionBlock(context.getApplicationContext(),
                rewardsListener(promise));
    }

    public void getRewardHistoryForProgram(String programId, double historyType, Promise promise) {
        if (TextUtils.isEmpty(programId)) {
            promise.reject(TECHNOLOGY_ERROR, "Invalid Program Id");
            return;
        }
        BrandKinesis.getBKInstance().getRewardHistoryForProgramId(context.getApplicationContext(), programId,
                (int) historyType, rewardsListener(promise));
    }

    public void getRewardRulesForProgram(String programId, Promise promise) {
        if (TextUtils.isEmpty(programId)) {
            promise.reject(TECHNOLOGY_ERROR, "Invalid Program Id");
            return;
        }
        BrandKinesis.getBKInstance().getRewardDetailsForProgramId(context.getApplicationContext(), programId,
                rewardsListener(promise));
    }

    public void redeemRewardsForProgram(String programId, double transactionValue, double redeemValue,
                                        String tag, Promise promise) {
        if (TextUtils.isEmpty(programId)) {
            promise.reject(TECHNOLOGY_ERROR, "Invalid Program Id");
            return;
        }
        BrandKinesis.getBKInstance().redeemRewardsWithProgramId(context.getApplicationContext(), programId,
                (int) transactionValue, (int) redeemValue, tag, rewardsListener(promise));
    }

    /* Event emitter */

    public void addListener(String eventName) {
        List<Object> pending;
        synchronized (pendingEvents) {
            observedEvents.add(eventName);
            pending = pendingEvents.remove(eventName);
        }
        if (pending != null) {
            for (Object body : pending) {
                emit(eventName, body);
            }
        }
    }

    public void removeListeners(double count) {
        // Listener bookkeeping happens in JS.
    }

    /**
     * Sends an event to JS. Events raised before JS has subscribed to them (for example a
     * push click that cold-starts the app) are kept and delivered on subscription.
     * Bodies are plain Java objects so this is safe to call before React Native is loaded.
     */
    static void emit(String eventName, @Nullable Object body) {
        ReactApplicationContext ctx = reactContext;
        synchronized (pendingEvents) {
            boolean ready = ctx != null && ctx.hasActiveReactInstance() && observedEvents.contains(eventName);
            if (!ready) {
                List<Object> queue = pendingEvents.get(eventName);
                if (queue == null) {
                    queue = new ArrayList<>();
                    pendingEvents.put(eventName, queue);
                }
                if (queue.size() >= MAX_PENDING_PER_EVENT) {
                    queue.remove(0);
                }
                queue.add(body);
                return;
            }
        }
        try {
            ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                    .emit(eventName, UpshotConverter.toWritableMap(body));
        } catch (Exception e) {
            logException(e);
        }
    }

    /* Callbacks from the SDK, push service and push receiver */

    static void onAuthStatus(boolean status, @Nullable String error) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("error", error != null ? error : "");
        emit(EVENT_AUTH_STATUS, body);
        if (status) {
            synchronized (pendingPushClicks) {
                authenticatedInProcess = true;
            }
            fetchTokenFromFirebaseSdk();
        }
        // On failure too: the SDK still records what it can, rather than holding the click forever.
        flushPendingPushClicks();
    }

    /* Push clicks reported to the SDK */

    // BrandKinesis.isBkAuthenticated() reads true before the first auth, so track it here.
    private static boolean authenticatedInProcess;
    private static final List<Bundle> pendingPushClicks = new ArrayList<>();
    @Nullable
    private static Context pushClickContext;
    private static final long PUSH_CLICK_MAX_WAIT_MS = 15000;

    /**
     * Reports a push tap to the SDK. The SDK processes it after a fixed delay without waiting for
     * authentication, so on a cold start (JS not loaded, SDK not initialised) the push-linked
     * activity fetch and the read-status call would fail. Until this process has seen an auth
     * result the click is held, then reported; it is reported anyway after
     * {@link #PUSH_CLICK_MAX_WAIT_MS} in case the app never initialises the SDK.
     */
    public static void reportPushClick(Context context, Bundle bundle) {
        if (context == null || bundle == null) {
            return;
        }
        synchronized (pendingPushClicks) {
            if (!authenticatedInProcess) {
                pushClickContext = context.getApplicationContext();
                pendingPushClicks.add(new Bundle(bundle));
                new Handler(Looper.getMainLooper())
                        .postDelayed(UpshotModuleImpl::flushPendingPushClicks, PUSH_CLICK_MAX_WAIT_MS);
                return;
            }
        }
        handlePushClick(context.getApplicationContext(), bundle);
    }

    private static void flushPendingPushClicks() {
        List<Bundle> clicks;
        Context ctx;
        synchronized (pendingPushClicks) {
            if (pendingPushClicks.isEmpty()) {
                return;
            }
            clicks = new ArrayList<>(pendingPushClicks);
            pendingPushClicks.clear();
            ctx = pushClickContext;
        }
        for (Bundle click : clicks) {
            handlePushClick(ctx, click);
        }
    }

    private static void handlePushClick(@Nullable Context context, Bundle bundle) {
        if (context == null) {
            return;
        }
        try {
            BrandKinesis.getBKInstance().handlePushNotification(context, bundle);
        } catch (Exception e) {
            logException(e);
        }
    }

    static void onCampaignDetailsLoaded() {
        emit(EVENT_CAMPAIGN_DETAILS_LOADED, new HashMap<String, Object>());
    }

    static void onActivityCreated(@Nullable BKActivityTypes type) {
        emit(EVENT_ACTIVITY_DID_APPEAR, activityBody(type));
    }

    static void onActivityDestroyed(@Nullable BKActivityTypes type) {
        emit(EVENT_ACTIVITY_DID_DISMISS, activityBody(type));
    }

    static void onActivitySkipped(@Nullable BKActivityTypes type) {
        emit(EVENT_ACTIVITY_SKIP, activityBody(type));
    }

    static void onActivityError(@Nullable BKActivityError error) {
        if (error == null) {
            return;
        }
        BKActivityTypes type = error.getActivityType();
        Map<String, Object> body = new HashMap<>();
        body.put("code", error.getCode());
        body.put("error", error.getMessage());
        // Null when nothing matched a request by id; iOS reports "any" (-1) in that case.
        body.put("activityType", type != null ? type.getValue() : BKActivityTypes.ACTIVITY_ANY.getValue());
        body.put("tag", error.getTag());
        body.put("activityId", error.getActivityId());
        emit(EVENT_ACTIVITY_ERROR, body);
    }

    static void onDeepLink(@Nullable BKActivityTypes type, @Nullable Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return;
        }
        Map<String, Object> body = new HashMap<>(params);
        if (type != null) {
            body.put("activityType", type.getValue());
        }
        emit(EVENT_DEEP_LINK, body);
    }

    static void onWebScreenDidAppear(@Nullable BKWebScreenType type) {
        Map<String, Object> body = new HashMap<>();
        body.put("screen", webScreenName(type));
        emit(EVENT_WEB_SCREEN_DID_APPEAR, body);
    }

    public static void sendRegistrationToServer(@Nullable String token) {
        if (TextUtils.isEmpty(token)) {
            return;
        }
        sendDeviceTokenToUpshot(token);
        Map<String, Object> body = new HashMap<>();
        body.put("token", token);
        emit(EVENT_PUSH_TOKEN, body);
    }

    /** @param pushPayload the push bundle as a JSON string */
    public static void sendPushClickPayload(String pushPayload) {
        Object payload = UpshotConverter.parseJson(pushPayload);
        pushClickPayload = payload;
        Map<String, Object> body = new HashMap<>();
        body.put("payload", payload);
        emit(EVENT_PUSH_PAYLOAD, body);
    }

    /** @param deeplinkInfo the button / image deeplink as a JSON string */
    public static void sendDeeplinkInfo(String deeplinkInfo) {
        Map<String, Object> body = new HashMap<>();
        body.put("payload", UpshotConverter.parseJson(deeplinkInfo));
        emit(EVENT_PUSH_CLICK_INFO, body);
    }

    public static String bundleToJsonString(Bundle bundle) {
        JSONObject json = new JSONObject();
        for (String key : bundle.keySet()) {
            try {
                json.put(key, JSONObject.wrap(bundle.get(key)));
            } catch (Exception e) {
                logException(e);
            }
        }
        return json.toString();
    }

    public static void logException(Exception e) {
        if (BuildConfig.DEBUG) {
            Log.w(TAG, e);
        }
    }

    /* Helpers */

    private Context currentContext() {
        Activity activity = context.getCurrentActivity();
        return activity != null ? activity : context.getApplicationContext();
    }

    private static Map<String, Object> activityBody(@Nullable BKActivityTypes type) {
        Map<String, Object> body = new HashMap<>();
        body.put("activityType", type != null ? type.getValue() : BKActivityTypes.ACTIVITY_GENERIC.getValue());
        return body;
    }

    private static String webScreenName(@Nullable BKWebScreenType type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case USER_BADGES:
                return "userBadges";
            case NOTIFICATION_LIST:
                return "notificationList";
            case FUNZONE:
                return "funzone";
            default:
                return type.name();
        }
    }

    private static void sendDeviceTokenToUpshot(@Nullable String token) {
        if (TextUtils.isEmpty(token)) {
            return;
        }
        try {
            Bundle userInfo = new Bundle();
            userInfo.putString(BKUserInfo.BKExternalIds.GCM, token);
            BrandKinesis.getBKInstance().setUserInfoBundle(userInfo, uploadSuccess -> {
            });
        } catch (Exception e) {
            logException(e);
        }
    }

    private static void fetchTokenFromFirebaseSdk() {
        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    sendRegistrationToServer(task.getResult());
                }
            });
        } catch (Exception e) {
            logException(e);
        }
    }
}
