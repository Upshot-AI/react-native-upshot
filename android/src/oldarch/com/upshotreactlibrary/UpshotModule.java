package com.upshotreactlibrary;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableMap;

/** Old-architecture module. Keep in sync with src/NativeUpshot.ts. */
public class UpshotModule extends ReactContextBaseJavaModule {

    private final UpshotModuleImpl impl;

    public UpshotModule(ReactApplicationContext reactContext) {
        super(reactContext);
        impl = new UpshotModuleImpl(reactContext);
    }

    @NonNull
    @Override
    public String getName() {
        return UpshotModuleImpl.NAME;
    }

    @ReactMethod
    public void initializeUpshotUsingOptions(ReadableMap options) {
        impl.initializeUpshotUsingOptions(options);
    }

    @ReactMethod
    public void initializeUpshot() {
        impl.initializeUpshot();
    }

    @ReactMethod
    public void terminate() {
        impl.terminate();
    }

    @ReactMethod
    public void setDispatchInterval(double seconds) {
        impl.setDispatchInterval(seconds);
    }

    @ReactMethod
    public void setSessionTimeout(double milliseconds) {
        impl.setSessionTimeout(milliseconds);
    }

    @ReactMethod
    public void isAuthenticated(Promise promise) {
        impl.isAuthenticated(promise);
    }

    @ReactMethod
    public void resetData() {
        impl.resetData();
    }

    @ReactMethod
    public void createPageViewEvent(String screenName, Promise promise) {
        impl.createPageViewEvent(screenName, promise);
    }

    @ReactMethod
    public void createCustomEvent(String eventName, ReadableMap payload, boolean isTimed, Promise promise) {
        impl.createCustomEvent(eventName, payload, isTimed, promise);
    }

    @ReactMethod
    public void setValueAndClose(ReadableMap payload, String eventId) {
        impl.setValueAndClose(payload, eventId);
    }

    @ReactMethod
    public void closeEventForId(String eventId) {
        impl.closeEventForId(eventId);
    }

    @ReactMethod
    public void dispatchEventsWithTimedEvents(boolean timed, Promise promise) {
        impl.dispatchEventsWithTimedEvents(timed, promise);
    }

    @ReactMethod
    public void createLocationEvent(double latitude, double longitude) {
        impl.createLocationEvent(latitude, longitude);
    }

    @ReactMethod
    public void setLocation(double latitude, double longitude, @Nullable String city,
                            @Nullable String state, @Nullable String country) {
        impl.setLocation(latitude, longitude, city, state, country);
    }

    @ReactMethod
    public void createAttributionEvent(ReadableMap payload, Promise promise) {
        impl.createAttributionEvent(payload, promise);
    }

    @ReactMethod
    public void setUserProfile(ReadableMap profile, Promise promise) {
        impl.setUserProfile(profile, promise);
    }

    @ReactMethod
    public void getUserDetails(Promise promise) {
        impl.getUserDetails(promise);
    }

    @ReactMethod
    public void getUserId(Promise promise) {
        impl.getUserId(promise);
    }

    @ReactMethod
    public void getSDKVersion(Promise promise) {
        impl.getSDKVersion(promise);
    }

    @ReactMethod
    public void disableUser(Promise promise) {
        impl.disableUser(promise);
    }

    @ReactMethod
    public void showActivityWithType(double type, String tag) {
        impl.showActivityWithType(type, tag);
    }

    @ReactMethod
    public void showActivityWithId(String activityId) {
        impl.showActivityWithId(activityId);
    }

    @ReactMethod
    public void showInteractiveTutorial(String tag) {
        impl.showInteractiveTutorial(tag);
    }

    @ReactMethod
    public void removeTutorials() {
        impl.removeTutorials();
    }

    @ReactMethod
    public void fetchInboxInfo(Promise promise) {
        impl.fetchInboxInfo(promise);
    }

    @ReactMethod
    public void getUserBadges(Promise promise) {
        impl.getUserBadges(promise);
    }

    @ReactMethod
    public void showUserBadgesScreen() {
        impl.showUserBadgesScreen();
    }

    @ReactMethod
    public void showNotificationListScreen() {
        impl.showNotificationListScreen();
    }

    @ReactMethod
    public void showFunzoneScreen() {
        impl.showFunzoneScreen();
    }

    @ReactMethod
    public void registerForPush() {
        impl.registerForPush();
    }

    @ReactMethod
    public void sendDeviceToken(String token) {
        impl.sendDeviceToken(token);
    }

    @ReactMethod
    public void sendPushDataToUpshot(ReadableMap payload) {
        impl.sendPushDataToUpshot(payload);
    }

    @ReactMethod
    public void displayNotification(ReadableMap payload) {
        impl.displayNotification(payload);
    }

    @ReactMethod
    public void getPushClickPayload(Promise promise) {
        impl.getPushClickPayload(promise);
    }

    @ReactMethod
    public void getNotificationList(ReadableMap options, Promise promise) {
        impl.getNotificationList(options, promise);
    }

    @ReactMethod
    public void getUnreadNotificationsCount(double inboxType, double fromLastDays, Promise promise) {
        impl.getUnreadNotificationsCount(inboxType, fromLastDays, promise);
    }

    @ReactMethod
    public void updateNotificationReadStatus(String notificationId, Promise promise) {
        impl.updateNotificationReadStatus(notificationId, promise);
    }

    @ReactMethod
    public void getStreaksData(Promise promise) {
        impl.getStreaksData(promise);
    }

    @ReactMethod
    public void getRewardsList(Promise promise) {
        impl.getRewardsList(promise);
    }

    @ReactMethod
    public void getRewardHistoryForProgram(String programId, double historyType, Promise promise) {
        impl.getRewardHistoryForProgram(programId, historyType, promise);
    }

    @ReactMethod
    public void getRewardRulesForProgram(String programId, Promise promise) {
        impl.getRewardRulesForProgram(programId, promise);
    }

    @ReactMethod
    public void redeemRewardsForProgram(String programId, double transactionValue, double redeemValue, String tag, Promise promise) {
        impl.redeemRewardsForProgram(programId, transactionValue, redeemValue, tag, promise);
    }

    @ReactMethod
    public void addListener(String eventName) {
        impl.addListener(eventName);
    }

    @ReactMethod
    public void removeListeners(double count) {
        impl.removeListeners(count);
    }
}
