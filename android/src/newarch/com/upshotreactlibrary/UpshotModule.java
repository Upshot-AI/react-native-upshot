package com.upshotreactlibrary;

import androidx.annotation.Nullable;

import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReadableMap;

/** New Architecture (TurboModule) module, backed by the codegen spec NativeUpshotSpec. */
public class UpshotModule extends NativeUpshotSpec {

    private final UpshotModuleImpl impl;

    public UpshotModule(ReactApplicationContext reactContext) {
        super(reactContext);
        impl = new UpshotModuleImpl(reactContext);
    }

    @Override
    public void initializeUpshotUsingOptions(ReadableMap options) {
        impl.initializeUpshotUsingOptions(options);
    }

    @Override
    public void initializeUpshot() {
        impl.initializeUpshot();
    }

    @Override
    public void terminate() {
        impl.terminate();
    }

    @Override
    public void setDispatchInterval(double seconds) {
        impl.setDispatchInterval(seconds);
    }

    @Override
    public void setSessionTimeout(double milliseconds) {
        impl.setSessionTimeout(milliseconds);
    }

    @Override
    public void isAuthenticated(Promise promise) {
        impl.isAuthenticated(promise);
    }

    @Override
    public void resetData() {
        impl.resetData();
    }

    @Override
    public void createPageViewEvent(String screenName, Promise promise) {
        impl.createPageViewEvent(screenName, promise);
    }

    @Override
    public void createCustomEvent(String eventName, ReadableMap payload, boolean isTimed, Promise promise) {
        impl.createCustomEvent(eventName, payload, isTimed, promise);
    }

    @Override
    public void setValueAndClose(ReadableMap payload, String eventId) {
        impl.setValueAndClose(payload, eventId);
    }

    @Override
    public void closeEventForId(String eventId) {
        impl.closeEventForId(eventId);
    }

    @Override
    public void dispatchEventsWithTimedEvents(boolean timed, Promise promise) {
        impl.dispatchEventsWithTimedEvents(timed, promise);
    }

    @Override
    public void createLocationEvent(double latitude, double longitude) {
        impl.createLocationEvent(latitude, longitude);
    }

    @Override
    public void setLocation(double latitude, double longitude, @Nullable String city,
                            @Nullable String state, @Nullable String country) {
        impl.setLocation(latitude, longitude, city, state, country);
    }

    @Override
    public void createAttributionEvent(ReadableMap payload, Promise promise) {
        impl.createAttributionEvent(payload, promise);
    }

    @Override
    public void setUserProfile(ReadableMap profile, Promise promise) {
        impl.setUserProfile(profile, promise);
    }

    @Override
    public void getUserDetails(Promise promise) {
        impl.getUserDetails(promise);
    }

    @Override
    public void getUserId(Promise promise) {
        impl.getUserId(promise);
    }

    @Override
    public void getSDKVersion(Promise promise) {
        impl.getSDKVersion(promise);
    }

    @Override
    public void disableUser(Promise promise) {
        impl.disableUser(promise);
    }

    @Override
    public void showActivityWithType(double type, String tag) {
        impl.showActivityWithType(type, tag);
    }

    @Override
    public void showActivityWithId(String activityId) {
        impl.showActivityWithId(activityId);
    }

    @Override
    public void showInteractiveTutorial(String tag) {
        impl.showInteractiveTutorial(tag);
    }

    @Override
    public void removeTutorials() {
        impl.removeTutorials();
    }

    @Override
    public void fetchInboxInfo(Promise promise) {
        impl.fetchInboxInfo(promise);
    }

    @Override
    public void getUserBadges(Promise promise) {
        impl.getUserBadges(promise);
    }

    @Override
    public void showUserBadgesScreen() {
        impl.showUserBadgesScreen();
    }

    @Override
    public void showNotificationListScreen() {
        impl.showNotificationListScreen();
    }

    @Override
    public void showFunzoneScreen() {
        impl.showFunzoneScreen();
    }

    @Override
    public void registerForPush() {
        impl.registerForPush();
    }

    @Override
    public void sendDeviceToken(String token) {
        impl.sendDeviceToken(token);
    }

    @Override
    public void sendPushDataToUpshot(ReadableMap payload) {
        impl.sendPushDataToUpshot(payload);
    }

    @Override
    public void displayNotification(ReadableMap payload) {
        impl.displayNotification(payload);
    }

    @Override
    public void getPushClickPayload(Promise promise) {
        impl.getPushClickPayload(promise);
    }

    @Override
    public void getNotificationList(ReadableMap options, Promise promise) {
        impl.getNotificationList(options, promise);
    }

    @Override
    public void getUnreadNotificationsCount(double inboxType, double fromLastDays, Promise promise) {
        impl.getUnreadNotificationsCount(inboxType, fromLastDays, promise);
    }

    @Override
    public void updateNotificationReadStatus(String notificationId, Promise promise) {
        impl.updateNotificationReadStatus(notificationId, promise);
    }

    @Override
    public void getStreaksData(Promise promise) {
        impl.getStreaksData(promise);
    }

    @Override
    public void getRewardsList(Promise promise) {
        impl.getRewardsList(promise);
    }

    @Override
    public void getRewardHistoryForProgram(String programId, double historyType, Promise promise) {
        impl.getRewardHistoryForProgram(programId, historyType, promise);
    }

    @Override
    public void getRewardRulesForProgram(String programId, Promise promise) {
        impl.getRewardRulesForProgram(programId, promise);
    }

    @Override
    public void redeemRewardsForProgram(String programId, double transactionValue, double redeemValue, String tag, Promise promise) {
        impl.redeemRewardsForProgram(programId, transactionValue, redeemValue, tag, promise);
    }

    @Override
    public void addListener(String eventName) {
        impl.addListener(eventName);
    }

    @Override
    public void removeListeners(double count) {
        impl.removeListeners(count);
    }
}
