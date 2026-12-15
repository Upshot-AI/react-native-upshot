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
import com.brandkinesis.utils.BKAppStatusUtil;
import com.brandkinesis.webscreen.BKWebScreenType;

import java.util.HashMap;
import java.util.Map;

/**
 * Owns SDK initialisation and the app foreground/background cycle.
 *
 * The Upshot SDK expects to be terminated when the app goes to the background and
 * re-initialised when it comes back (its session-timeout logic runs on re-init).
 * Apps can extend {@link UpshotApplication} to get this from process start; otherwise
 * it is registered the first time JS initialises the SDK.
 */
final class UpshotLifecycle implements BKAppStatusUtil.BKAppStatusListener {

    private static final String INIT_CONFIG = "Config";
    private static final String INIT_OPTIONS = "Options";
    private static final String TECHNOLOGY_TYPE = "ReactNative";

    private static final UpshotLifecycle INSTANCE = new UpshotLifecycle();

    @Nullable
    private Application application;
    private boolean registered;
    @Nullable
    private String initType;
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
        if (!registered && application != null) {
            registered = true;
            BKAppStatusUtil.getInstance().register(application, this);
        }
    }

    @Nullable
    Application getApplication() {
        return application;
    }

    synchronized void initUsingOptions(Context context, Bundle initOptions) {
        register(context);
        initType = INIT_OPTIONS;
        options = initOptions;
        startUsingOptions();
    }

    synchronized void initUsingConfig(Context context) {
        register(context);
        initType = INIT_CONFIG;
        options = null;
        startUsingConfig();
    }

    void terminate() {
        if (application != null) {
            BrandKinesis.getBKInstance().terminate(application);
        }
    }

    private void startUsingOptions() {
        if (application == null || options == null) {
            return;
        }
        try {
            setGlobalCallback();
            BrandKinesis.initialiseBrandKinesis(application, new Bundle(options), null);
            BrandKinesis.getBKInstance().setTechnologyType(application, TECHNOLOGY_TYPE);
        } catch (Exception e) {
            UpshotModuleImpl.logException(e);
        }
    }

    private void startUsingConfig() {
        if (application == null) {
            return;
        }
        try {
            setGlobalCallback();
            BrandKinesis.initialiseBrandKinesis(application, new BKAuthCallback() {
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

    /* BKAppStatusListener */

    @Override
    public synchronized void onAppComesForeground(Activity activity) {
        if (INIT_CONFIG.equals(initType)) {
            startUsingConfig();
        } else if (INIT_OPTIONS.equals(initType)) {
            startUsingOptions();
        }
    }

    @Override
    public void onAppGoesBackground() {
        terminate();
    }

    @Override
    public void onAppRemovedFromRecentsList() {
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
