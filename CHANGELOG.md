# Changelog

## 1.0.0

Targets the Upshot 2.0 native SDKs and supports React Native 0.74 through current releases,
on both the old architecture and the New Architecture.

### Added
- New Architecture support (TurboModule via codegen, bridgeless mode). The same package
  works on the old architecture.
- TypeScript sources with typed options, profile, responses and event payloads.
- Promise return values for every method that returns data.
- Web screens: `showUserBadgesScreen`, `showNotificationListScreen`, `showFunzoneScreen` and the
  `UpshotWebScreenDidAppear` / `UpshotWebScreenDidDismiss` / `UpshotWebScreenAction` events.
- `getNotificationList` accepts an options object with `filter` (`all`/`read`/`unread`) and `search`.
- `setSessionTimeout` (Android), `isAuthenticated`, `resetData`,
  `initializeUpshot` (config-file init).
- `UpshotActivityType.scratchCard`, `generic`, `webComponent`;
  `UpshotEvents`; `UpshotWebScreen`.
- Profile keys `processing_opt` and `pushOptIn`.
- `setLocation(latitude, longitude, city?, state?, country?)` sets the user's profile location.
- `UpshotActivityError` carries `code`, `activityType`, `tag` and `activityId` alongside `error`;
  codes are in `UpshotActivityErrorCode`.
- `UpshotActivityWillAppear` event (iOS).
- Events raised before JS subscribes (cold-start push taps, auth result) are delivered on
  subscription on both platforms.

### Changed
- Native responses arrive as objects instead of JSON strings, with the same shape on iOS and Android.
- `getUserBadges` and `fetchInboxInfo` return the raw server response
  (`{ status, source_url, config, data }`), following the native SDKs.
- `getStreaksData` resolves `{ streakData }` on both platforms.
- Event payloads are objects: `UpshotPushToken` is `{ token }` on both platforms, and
  `UpshotPushPayload` / `UpshotOnPushClickInfo` carry `payload` as an object.
- `UpshotDeepLink` delivers `deepLink_keyValue` as an object and includes `activityType`.
- `UpshotApplication` is optional on Android.
- Push taps are reported to Upshot once the SDK has authenticated (at most 15 seconds later),
  so a tap that cold-starts the app no longer loses its linked action or read status.
- Android: the tap receiver and its `BkPushActionReceiver` meta-data are declared by the
  package. Before, taps never reached the receiver unless the app added that meta-data.
- Android: the receiver does not open the app again when the SDK already did
  (`BkPushLaunchActivity`).
- Android: built with AGP 8 namespace support, `react-android`, compile/target SDK 35, minSdk 21.
- iOS: minimum iOS 13.4; the podspec no longer excludes arm64 simulators or changes the host
  app's build settings.

### Deprecated
- The `bkFetchLocation` init option and `UpshotInitOptions.EnableLocation` are ignored: the
  native SDKs no longer capture location. Call `setLocation` instead. Passing the option logs a
  warning in development.

### Removed
- Ads: `UpshotAdsView`, the ad view manager and the `UpshotAdReady` event (removed from the native SDKs).
- Native UI customization (`bkEnableCustomization`) and `setFontStyles`.
- `showInboxNotificationScreen` options: the screen is server-configured. The method remains as
  a deprecated alias of `showNotificationListScreen`.
- `UpshotActivityType.fullscreenAd`, `UpshotInboxConfigOptions`, `UpshotInitOptions.EnableCustomisation`.

### Fixed
- iOS crashes when streaks data, user id or SDK version is missing, when inbox activities contain
  dates, and when the auth error is sent to JS.
- Android crash converting deeplink payloads with numbers, nested objects or arrays.
- Android crash returning reward and notification responses to JS.
- Android `updateNotificationReadStatus` invoking a callback twice or answering the wrong caller.
- iOS profile numbers were truncated to integers (custom attributes such as `9.99`).
- Android ignored gender / marital status "reset" and sent boolean opt-out flags as 0.
- Android `terminate()` did nothing; re-initialising with a different `appuid` was ignored.
- Android activities and web screens are presented from the current Activity.
- iOS `registerForPush` replaced the app's notification center delegate.
- iOS location events lost precision.

## Migrating from 0.x

Existing callback-style calls keep working and log a one-time deprecation warning in
development. The callbacks receive JSON strings, as before.

| 0.x | 1.0 |
|---|---|
| `createCustomEvent(name, JSON.stringify(data), timed, cb)` | `await createCustomEvent(name, data, timed)` |
| `setUserProfile(JSON.stringify(profile), cb)` | `await setUserProfile(profile)` |
| `getRewardsList(onSuccess, onError)` | `await getRewardsList()` (rejects on error) |
| `getNotificationList(limit, loadMore, days, ok, fail)` | `await getNotificationList({ limit, loadMore, fromLastDays: days })` |
| `getRewardRulesforProgram` | `getRewardRulesForProgram` |
| `showInboxNotificationScreen(options)` | `showNotificationListScreen()` |
| `JSON.parse(event.payload)` in `UpshotPushPayload` / `UpshotOnPushClickInfo` listeners | `event.payload` is already an object |
| `event` (a string) in `UpshotPushToken` listeners on iOS | `event.token` |
| `getUserBadges` → `{ active_list, inactive_list }` | `(await getUserBadges()).data` |
| `fetchInboxInfo` → `[{ name, activities }]` | `(await fetchInboxInfo()).data` |
| `setFontStyles`, `bkEnableCustomization`, `UpshotAdsView` | Removed |
| Android `MainApplication extends UpshotApplication` | Still supported, now optional |
