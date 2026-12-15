package com.upshotreactlibrary.upshot.push;

import android.os.Bundle;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.upshotreactlibrary.UpshotModuleImpl;

import java.util.Map;

/**
 * Renders Upshot pushes and forwards FCM tokens to Upshot. Declare it in the app's
 * AndroidManifest.xml, or call {@link UpshotModuleImpl#showUpshotPush} and
 * {@link UpshotModuleImpl#sendRegistrationToServer} from your own service.
 */
public class UpshotFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        UpshotModuleImpl.sendRegistrationToServer(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        try {
            Bundle bundle = new Bundle();
            for (Map.Entry<String, String> entry : remoteMessage.getData().entrySet()) {
                bundle.putString(entry.getKey(), entry.getValue());
            }
            UpshotModuleImpl.showUpshotPush(getApplicationContext(), bundle);
        } catch (Exception e) {
            UpshotModuleImpl.logException(e);
        }
    }
}
