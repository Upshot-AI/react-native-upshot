# react-native-upshotsdk

React Native bridge for the Upshot iOS and Android SDKs: events, user profile, in-app
actions (surveys, polls, trivia, mini games, scratch cards…), web screens (badges,
notification list, Fun Zone), push notifications, streaks and rewards.

- React Native **0.74 and later**, on the old architecture and the New Architecture
  (TurboModules, bridgeless). React Native 0.82+ is New Architecture only and is supported.
- iOS 13.4+, Android minSdk 21.

Upgrading from 0.x? See [CHANGELOG.md](CHANGELOG.md#migrating-from-0x).

## Installation

```sh
npm install react-native-upshotsdk
cd ios && pod install
```

Autolinking registers the module on both platforms.

### Android

The Upshot Android SDK is resolved from JitPack. Add it to the app's
`android/build.gradle` if it is not there already:

```groovy
allprojects {
    repositories {
        maven { url "https://jitpack.io" }
    }
}
```

To pin a different Upshot Android SDK build, set it in the same file:

```groovy
ext {
    upshotAndroidSdk = "com.github.Upshot-AI:upshot-android-sdk:<version>"
}
```

**Lifecycle (optional but recommended).** Make `MainApplication` extend
`com.upshotreactlibrary.UpshotApplication` so Upshot tracks sessions from process start and
creates the default notification channel. Without it, tracking starts the first time JS
calls `initializeUpshotUsingOptions`.

## Usage

```ts
import Upshot, { UpshotEvents, UpshotActivityType } from 'react-native-upshotsdk';

Upshot.addListener(UpshotEvents.AuthStatus, ({ status, error }) => {
  console.log('Upshot auth', status, error);
});

Upshot.initializeUpshotUsingOptions({
  bkApplicationID: '<app id>',
  bkApplicationOwnerID: '<owner id>',
  bkExceptionHandler: true,
  appuid: '<your user id>', // required for Lite app IDs
});

const eventId = await Upshot.createCustomEvent('purchase', { sku: 'A1', price: 9.99 }, false);
await Upshot.setUserProfile({ firstName: 'Ana', age: 30, plan: 'gold' });
Upshot.showActivityWithType(UpshotActivityType.any, 'home_screen');
```

Events that fire before JS subscribes (for example a push tap that cold-starts the app, or
the auth result) are kept and delivered as soon as you add a listener for them.

## API

All methods that return data return a Promise. The pre-1.0 callback arguments still work
but are deprecated.

### Initialisation

| Method | Notes |
|---|---|
| `initializeUpshotUsingOptions(options)` | Result arrives as `UpshotAuthStatus`. Calling again with a different `appuid` re-initialises. |
| `initializeUpshot()` | Initialises from a bundled `UpshotConfig.json`. |
| `terminate()` | |
| `setDispatchInterval(seconds)` | 10–120 seconds. |
| `setSessionTimeout(ms)` | Android only. On iOS set `sessionTimeout` in `UpshotConfig.json`. |
| `isAuthenticated(): Promise<boolean>` | |
| `resetData()` | Clears locally stored Upshot data. |

### Events

| Method | Notes |
|---|---|
| `createPageViewEvent(screenName): Promise<string \| null>` | Resolves the event id. |
| `createCustomEvent(name, payload, isTimed): Promise<string \| null>` | |
| `setValueAndClose(payload, eventId)` | Closes a timed event with extra data. |
| `closeEventForId(eventId)` | |
| `dispatchEventsWithTimedEvents(timed): Promise<boolean>` | |
| `createLocationEvent(latitude, longitude)` | |
| `createAttributionEvent(payload): Promise<string \| null>` | Keys in `UpshotAttribution`. |

### User

| Method | Notes |
|---|---|
| `setUserProfile(profile): Promise<boolean>` | Predefined keys are typed in `UpshotUserProfile`; any other key is a custom attribute. Use `UpshotGender` / `UpshotMaritalStatus` for those fields. |
| `setLocation(latitude, longitude, city?, state?, country?)` | Sets the profile location; the SDK never captures it itself. Kept in memory only, so call it on every launch. Can be called before initialisation. Does not fire a rules event: use `createLocationEvent` for that. |
| `getUserDetails(): Promise<object>` | |
| `getUserId(): Promise<string>` | |
| `getSDKVersion(): Promise<string>` | Native SDK version. |
| `disableUser(): Promise<boolean>` | GDPR delete. |

### Actions and web screens

| Method | Notes |
|---|---|
| `showActivityWithType(type, tag)` | `type` from `UpshotActivityType`. Use `any` with a tag for types newer than this package. |
| `showActivityWithId(activityId)` | |
| `showInteractiveTutorial(tag)` | |
| `removeTutorials()` | Android only. |
| `fetchInboxInfo(): Promise<object>` | Fun Zone list: `{ status, source_url, config, data: [{ name, activities }] }`. |
| `getUserBadges(): Promise<object>` | `{ status, source_url, config, data: { active_list, inactive_list } }`. |
| `showUserBadgesScreen()` / `showNotificationListScreen()` / `showFunzoneScreen()` | Full-screen, server-configured. Emit `UpshotWebScreenDidAppear` / `UpshotWebScreenDidDismiss`. |

### Notifications

| Method | Notes |
|---|---|
| `registerForPush()` | Asks for permission (iOS; Android 13+) and registers for remote notifications. |
| `sendDeviceToken(token)` | |
| `sendPushDataToUpshot(payload)` | Reports a push tap to Upshot. Only for taps your own code handles: taps forwarded as described under Push notifications are already reported, and calling this again counts them twice. |
| `displayNotification(payload)` | Android only: renders an Upshot data message. |
| `getPushClickPayload(): Promise<object \| null>` | Last tapped push, cleared once read. |
| `getNotificationList({ limit, loadMore, fromLastDays, filter, search }): Promise<object[]>` | `filter`: `all`, `read` or `unread`. |
| `getUnreadNotificationsCount(inboxType, fromLastDays): Promise<number>` | `inboxType`: 1 in-app, 2 push, 3 all. |
| `updateNotificationReadStatus(id): Promise<{ status, error }>` | |

### Streaks and rewards

| Method | Notes |
|---|---|
| `getStreaksData(): Promise<{ streakData }>` | |
| `getRewardsList(): Promise<object>` | |
| `getRewardHistoryForProgram(programId, historyType)` | `historyType` from `UpshotRewardHistory`. |
| `getRewardRulesForProgram(programId)` | |
| `redeemRewardsForProgram(programId, transactionValue, redeemValue, tag)` | |

Reward and notification-list Promises reject with code `E_UPSHOT` on failure.

### Listeners

```ts
const sub = Upshot.addListener(UpshotEvents.DeepLink, (event) => { /* … */ });
sub?.remove();
```

| Event | Payload |
|---|---|
| `UpshotAuthStatus` | `{ status, error }` |
| `UpshotActivityWillAppear` | `{ activityType }` (iOS) |
| `UpshotActivityDidAppear`, `UpshotActivityDidDismiss`, `UpshotActivitySkip` | `{ activityType }` |
| `UpshotActivityError` | `{ code, error, activityType, tag, activityId }`. `code` from `UpshotActivityErrorCode`. |
| `UpshotDeepLink` | `{ deepLink }` or `{ deepLink_keyValue: {…} }`, or the campaign's callback data; plus `activityType` |
| `UpshotCampaignDetailsLoaded` | `{}` |
| `UpshotPushToken` | `{ token }` |
| `UpshotPushPayload` | `{ payload: {…} }` |
| `UpshotOnPushClickInfo` | `{ payload: {…} }` |
| `UpshotWebScreenDidAppear`, `UpshotWebScreenDidDismiss` | `{ screen }` |
| `UpshotWebScreenAction` | `{ screen, action, payload }` (Android) |

## Push notifications

### iOS

Make your `AppDelegate` the notification center delegate **before launch finishes**, and
forward the token and notification taps:

```objc
#import <UserNotifications/UserNotifications.h>
#import "UpshotUtility.h"

@interface AppDelegate () <UNUserNotificationCenterDelegate>
@end

- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)launchOptions {
  // Required for taps that launch the app from a killed state: iOS delivers that tap only to a
  // delegate that is set before this method returns. registerForPush() from JS is too late.
  [UNUserNotificationCenter currentNotificationCenter].delegate = self;
  // ... React Native setup
  return YES;
}

- (void)application:(UIApplication *)application didRegisterForRemoteNotificationsWithDeviceToken:(NSData *)deviceToken {
  [[UpshotUtility sharedUtility] applicationDidRegisterWithDeviceToken:deviceToken];
}

- (void)userNotificationCenter:(UNUserNotificationCenter *)center
    didReceiveNotificationResponse:(UNNotificationResponse *)response
             withCompletionHandler:(void (^)(void))completionHandler {
  [[UpshotUtility sharedUtility] didReceivePushNotifcationWithResponse:response.notification.request.content.userInfo];
  completionHandler();
}

// Without this, iOS does not show notifications while the app is in the foreground.
- (void)userNotificationCenter:(UNUserNotificationCenter *)center
       willPresentNotification:(UNNotification *)notification
         withCompletionHandler:(void (^)(UNNotificationPresentationOptions))completionHandler {
  completionHandler(UNNotificationPresentationOptionBanner | UNNotificationPresentationOptionList
                    | UNNotificationPresentationOptionSound | UNNotificationPresentationOptionBadge);
}
```

In a Swift `AppDelegate`, import `UpshotUtility.h` through the bridging header and do the same.
`registerForPush()` only sets the `UNUserNotificationCenter` delegate when none is set, so
it does not replace one installed by your app or another library.

If another library owns the notification center delegate (for example
`@react-native-firebase/messaging` or `react-native-notifications`), call
`didReceivePushNotifcationWithResponse:` from that library's tap handler instead.

### Android

The tap receiver (`UpshotPushAction`) and the `BkPushActionReceiver` meta-data that
routes taps to it come from this package's manifest. Declare the messaging service and the
launch Activity in your app's `AndroidManifest.xml`:

```xml
<service
    android:name="com.upshotreactlibrary.upshot.push.UpshotFirebaseMessagingService"
    android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>

<!-- Recommended: the Activity the SDK opens on a tap. The SDK starts it from its own visible
     screen. Without it, the app is opened from a broadcast receiver, a background launch that
     Android 10+ can block, so a tap may report the click without opening the app. -->
<meta-data android:name="BkPushLaunchActivity" android:value="com.yourapp.MainActivity" />

<!-- Optional -->
<meta-data android:name="UpshotPushSmallIcon" android:value="ic_notification" />
<meta-data android:name="UpshotPushSmallIconColor" android:value="#FF5722" />
<!-- Show Upshot pushes while the app is in the foreground (default false: not shown). -->
<meta-data android:name="UpshotAllowForegroundPush" android:value="true" />
```

To handle taps with your own receiver instead, override the meta-data
(`tools:replace="android:value"`) and call `UpshotModuleImpl.sendPushClickPayload`,
`UpshotModuleImpl.sendDeeplinkInfo` and `UpshotModuleImpl.reportPushClick` from it.

### Tap timing

Push-tap events (`UpshotPushPayload`, `UpshotOnPushClickInfo`) are kept until JS adds a
listener for them, so a slow cold start does not lose them; `getPushClickPayload()` returns the
last tap too. The tap is reported to Upshot once the SDK has authenticated (or after 15
seconds), because the native SDKs cannot load a push's linked action or mark it read before
then.

If the app already has a `FirebaseMessagingService` (for example from
`@react-native-firebase/messaging`), keep yours and forward to Upshot instead:

```java
UpshotModuleImpl.sendRegistrationToServer(token);   // in onNewToken
UpshotModuleImpl.showUpshotPush(context, bundle);    // in onMessageReceived; false if not an Upshot push
```

## License

MIT
