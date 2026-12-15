package com.upshotreactlibrary;

import android.content.Intent;
import android.os.Bundle;

import com.facebook.react.ReactActivity;

/**
 * Optional base class for MainActivity. Forwards push-click deeplink info delivered
 * through the launch intent to the `UpshotOnPushClickInfo` event.
 */
public class UpshotActivity extends ReactActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        forwardDeeplinkInfo(getIntent());
    }

    @Override
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        forwardDeeplinkInfo(intent);
    }

    private static void forwardDeeplinkInfo(Intent intent) {
        if (intent == null) {
            return;
        }
        String deeplinkInfo = intent.getStringExtra("deeplinkInfo");
        if (deeplinkInfo != null && !deeplinkInfo.isEmpty()) {
            UpshotModuleImpl.sendDeeplinkInfo(deeplinkInfo);
        }
    }
}
