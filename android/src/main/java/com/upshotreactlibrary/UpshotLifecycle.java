package com.upshotreactlibrary;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.brandkinesis.BrandKinesis;
import com.brandkinesis.activitymanager.BKActivityError;
import com.brandkinesis.activitymanager.BKActivityTypes;
import com.brandkinesis.callback.BKAuthCallback;
import com.brandkinesis.callback.BrandKinesisCallback;
import com.brandkinesis.webscreen.BKWebScreenType;

import java.util.HashMap;
import java.util.Map;

/**
 * Owns SDK initialisation and the global callback.
 *
 * The app's foreground/background cycle is not handled here: the Android SDK observes it itself
 * and resumes the session, or starts a new one after the session timeout. Terminating on every
 * background (as 1.x did) would end the session each time.
 */
final class UpshotLifecycle {

    private static final String TECHNOLOGY_TYPE = "ReactNative";

    private static final UpshotLifecycle INSTANCE = new UpshotLifecycle();

    @Nullable
    private Application application;
    @Nullable
    private Bundle options;

    private UpshotLifecycle() {
    }

    static UpshotLifecycle get() {
        return INSTANCE;
    }

    synchronized void register(Context context) {
        if (application == null) {
            application = (Application) context.getApplicationContext();
        }
    }

    @Nullable
    Application getApplication() {
        return application;
    }

    synchronized void initUsingOptions(Context context, @Nullable Activity activity, Bundle initOptions) {
        register(context);
        options = initOptions;
        startUsingOptions(activity);
    }

    synchronized void initUsingConfig(Context context, @Nullable Activity activity) {
        register(context);
        options = null;
        startUsingConfig(activity);
    }

    void terminate() {
        if (application != null) {
            BrandKinesis.getBKInstance().terminate(application);
        }
    }

    /**
     * The visible Activity if there is one, otherwise the Application. The SDK shows its overlays
     * (actions and web screens) in the resumed Activity, and it only sees an Activity that resumed
     * before initialisation, as here, when that Activity is passed in.
     */
    private Context initContext(@Nullable Activity activity) {
        return activity != null ? activity : application;
    }

    private void startUsingOptions(@Nullable Activity activity) {
        if (application == null || options == null) {
            return;
        }
        try {
            setGlobalCallback();
            BrandKinesis.initialiseBrandKinesis(initContext(activity), new Bundle(options), null);
            BrandKinesis.getBKInstance().setTechnologyType(application, TECHNOLOGY_TYPE);
        } catch (Exception e) {
            UpshotModuleImpl.logException(e);
        }
    }

    private void startUsingConfig(@Nullable Activity activity) {
        if (application == null) {
            return;
        }
        try {
            setGlobalCallback();
            BrandKinesis.initialiseBrandKinesis(initContext(activity), new BKAuthCallback() {
                @Override
                public void onAuthenticationError(String errorMsg) {
                    UpshotModuleImpl.onAuthStatus(false, errorMsg);
                }

                @Override
                public void onAuthenticationSuccess() {
                    UpshotModuleImpl.onAuthStatus(true, "");
                }
            });
            BrandKinesis.getBKInstance().setTechnologyType(application, TECHNOLOGY_TYPE);
        } catch (Exception e) {
            UpshotModuleImpl.logException(e);
        }
    }

    private static void setGlobalCallback() {
        BrandKinesis.getBKInstance().setBrandkinesisCallback(new BrandKinesisCallback() {
            @Override
            public void onAuthenticationError(String errorMsg) {
                UpshotModuleImpl.onAuthStatus(false, errorMsg);
            }

            @Override
            public void onAuthenticationSuccess() {
                UpshotModuleImpl.onAuthStatus(true, "");
            }

            @Override
            public void brandkinesisCampaignDetailsLoaded() {
                UpshotModuleImpl.onCampaignDetailsLoaded();
            }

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

            @Override
            public void brandKinesisWebScreenWillPresent(BKWebScreenType type) {
                UpshotModuleImpl.onWebScreenDidAppear(type);
            }

            @Override
            public void brandKinesisWebScreenDidDismiss(BKWebScreenType type) {
                // Dismissal is reported by the per-call listener in UpshotModuleImpl.
            }

            @Override
            public void brandKinesisInteractiveTutorialInfoForPlugin(String jsonData) {
            }

            @Override
            public void onBadgesAvailable(HashMap<String, Object> response) {
            }

            @Override
            public void onMessagesAvailable(HashMap<String, Object> response) {
            }

            @Override
            public void notificationsResponse(Object response) {
            }

            @Override
            public void onErrorReceived(Object response) {
            }

            @Override
            public void notificationsCount(int count) {
            }

            @Override
            public void onUserInfoUploaded(boolean uploadSuccess) {
            }

            @Override
            public void userStateCompletion(boolean status) {
            }
        });
    }
}
