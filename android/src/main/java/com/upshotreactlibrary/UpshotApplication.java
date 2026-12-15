package com.upshotreactlibrary;

import android.annotation.TargetApi;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dalvik.system.ZipPathValidator;

/**
 * Optional base class for the host app's Application. Extending it registers the
 * Upshot foreground/background lifecycle at process start and creates the default
 * notification channel. Without it, the lifecycle is registered on the first
 * `initializeUpshotUsingOptions` call from JS.
 */
public class UpshotApplication extends Application {

    private static Application application;

    @Override
    public void onCreate() {
        super.onCreate();
        application = this;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            registerChannel();
        }
        if (Build.VERSION.SDK_INT >= 34) {
            ZipPathValidator.clearCallback();
        }
        UpshotLifecycle.get().register(this);
    }

    public static Application get() {
        return application != null ? application : UpshotLifecycle.get().getApplication();
    }

    @TargetApi(Build.VERSION_CODES.O)
    private void registerChannel() {
        try {
            String notificationsChannelId = "notifications";
            NotificationManager notificationManager = (NotificationManager) getSystemService(
                    Context.NOTIFICATION_SERVICE);
            if (notificationManager == null) {
                return;
            }
            List<NotificationChannel> channels = notificationManager.getNotificationChannels();
            if (channels == null) {
                return;
            }
            NotificationChannel existingChanel = null;
            int count = 0;
            for (NotificationChannel channel : channels) {
                String fullId = channel.getId();
                if (fullId.contains(notificationsChannelId)) {
                    existingChanel = channel;
                    String[] numbers = extractRegexMatches(fullId, "\\d+");
                    if (numbers.length > 0) {
                        count = Integer.valueOf(numbers[0]);
                    }
                    break;
                }
            }
            if (existingChanel != null) {
                if (existingChanel.getImportance() < NotificationManager.IMPORTANCE_DEFAULT) {
                    notificationManager.deleteNotificationChannel(existingChanel.getId());
                }
            }

            String newId = existingChanel == null ? notificationsChannelId + '_' + (count + 1) : existingChanel.getId();

            NotificationChannel channel = new NotificationChannel(
                    newId, notificationsChannelId, NotificationManager.IMPORTANCE_HIGH);
            channel.setLightColor(Color.GREEN);
            channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            notificationManager.createNotificationChannel(channel);
        } catch (Exception e) {
            UpshotModuleImpl.logException(e);
        }
    }

    private String[] extractRegexMatches(String source, String regex) {
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(source);

        ArrayList<String> matches = new ArrayList<>();
        while (matcher.find()) {
            matches.add(matcher.group());
        }

        String[] result = new String[matches.size()];
        matches.toArray(result);
        return result;
    }
}
