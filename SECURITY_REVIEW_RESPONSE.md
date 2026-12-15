# Security Review Response — Upshot React Native SDK

**Prepared by:** Upshot SDK Engineering
**Date:** 2026-07-01
**Scope reviewed:** `react-native-upshot` library + bundled `androidsdk` (BrandKinesis) source, verified against the
decompiled `upshotrn` demo APK the security team scanned.

This document responds to the four items flagged by the security team's static scan. Each is verified against source,
given a business justification where the behavior is intentional, marked as a false positive where the tool's inference
does not hold, and closed with a clear recommendation.

---

## Summary

| # | Finding | Location | Verdict | Recommendation |
|---|---------|----------|---------|----------------|
| 1 | Exported receiver `UpshotPushAction` | Integrating app `AndroidManifest.xml` | Behavior justified, but over-exported | Set `android:exported="false"` |
| 2 | Exported service `UpshotFirebaseMessagingService` | Integrating app `AndroidManifest.xml` | `MESSAGING_EVENT` filter required; over-exported | Set `android:exported="false"`, keep the filter |
| 3 | `getStringExtra` → `startActivity` in `UpshotPushAction` | `UpshotPushAction.java` | False positive for intent redirection | No change; residual data risk closed by #1 |
| 4 | `addJavascriptInterface` + `setJavaScriptEnabled(true)` | `BKCustomWebActivity`, `BKMiniGamesWebActivity` | Justified core feature; content is operator-configured via dashboard (Custom Action) | Safe as-is; optional hardening listed below |

**Key context that applies throughout:**

- The `react-native-upshot` library manifest (`android/src/main/AndroidManifest.xml`) is **empty**. The flagged
  `receiver`/`service` declarations — including the `android:exported="true"` values — live in the **integrating
  application's** manifest (the demo `upshotrn/android/app/src/main/AndroidManifest.xml`, lines 40–54). They are part of
  the app-side integration/setup, not compiled into the SDK.
- WebView content (custom actions, mini-games) is loaded from URLs/HTML supplied by the **authenticated Upshot campaign
  backend** (`BKParseCustomActionJson`, `BKParseMiniGamesActionJson`), not from end-user or third-party input.
- `minSdkVersion = 24`. The legacy `addJavascriptInterface` reflection RCE (CVE-2012-6636, affects API < 17) does **not**
  apply, and the `@JavascriptInterface` annotation gate is enforced by the platform.

---

## Finding 1 — Exported receiver `UpshotPushAction`

**Flagged:** `<receiver android:exported="true" android:name="com.upshotreactlibrary.upshot.push.UpshotPushAction">`
with an intent-filter for action `com.upshotreactlibrary.upshot.push.UpshotPushAction`.

**What it does (verified in `UpshotPushAction.onReceive`).** On notification tap it reads the `clickInfo`, `actionData`
and `appData` intent extras, parses `clickInfo` into a deeplink payload, forwards the payload to the React Native / JS
layer (`UpshotModule.sendPushClickPayload` / `sendDeeplinkInfo`), launches the **host app's own launcher activity**
— obtained via `getPackageManager().getLaunchIntentForPackage(context.getPackageName())`, i.e. hardcoded to the app's
own package — and calls `BrandKinesis.handlePushNotification`.

**Business justification.** This is the push-notification tap handler. On tap it must open the app and deliver the
campaign payload/deeplink so the app can route the user to the right screen. This behavior is legitimate and required
for push deep-linking.

**Risk assessment of `exported="true"`.** Because the receiver is world-exported with an intent-filter, any other app on
the device can broadcast `com.upshotreactlibrary.upshot.push.UpshotPushAction` with crafted extras. That would force the
app to launch and inject **attacker-controlled** `deeplinkInfo` / `appData` into the JS push-click/deeplink handlers
(a spoofed-push-click / deeplink-injection vector). The `startActivity` target itself is not exploitable — it always
resolves to the app's own launcher and cannot be redirected — so the concern is the injected **data**, not component
hijack.

**Recommendation — set `android:exported="false"`.** The receiver is triggered by the SDK's own notification
`PendingIntent`, which is delivered on the sender's identity regardless of the `exported` flag, so `exported="false"`
does not break notification taps. There is no business reason for this receiver to be reachable by other apps.
This change is app-side (integration manifest); the SDK README and demo should be updated to declare `exported="false"`.

> Note: the notification-building code that fires this receiver ships inside the compiled BrandKinesis AAR, so we could
> not confirm from source whether it targets the receiver by explicit component or by action. After flipping the flag,
> smoke-test by tapping a real push (expected: launch + deeplink continue to work with no regression).

---

## Finding 2 — Exported service `UpshotFirebaseMessagingService`

**Flagged:** `<service android:exported="true" android:name="...UpshotFirebaseMessagingService">` with an intent-filter
for `com.google.firebase.MESSAGING_EVENT`.

**Business justification (for the filter).** The `com.google.firebase.MESSAGING_EVENT` intent-filter is **required** —
it is the mechanism by which the Firebase Cloud Messaging SDK locates and dispatches to the app's messaging service.
It must remain. The service itself (`onNewToken`, `onMessageReceived`) is the standard FCM entry point used to register
the push token and build Upshot's enhanced push notifications.

**Risk assessment of `exported="true"`.** FCM message delivery does not require the service to be world-exported.
Firebase's own documented sample declares the messaging service with `android:exported="false"`. Leaving it `true`
exposes the component unnecessarily.

**Recommendation — set `android:exported="false"` and keep the `MESSAGING_EVENT` intent-filter.** This preserves FCM
delivery while removing the unnecessary external exposure.

---

## Finding 3 — `getStringExtra` → `startActivity` in `UpshotPushAction`

**Flagged:** `Intent.getStringExtra(...)` values flowing into `Context.startActivity(...)` (tool inference: potential
intent redirection).

**Verdict — false positive for intent redirection.** This is the same code path as Finding 1. The `startActivity` call
always targets the app's **own launcher activity** (resolved from `context.getPackageName()`, hardcoded to the app's own
package). It is not a redirection to an arbitrary or externally supplied component, so the "intent redirection /
component hijack" implication does not hold.

The `getStringExtra` values (`actionData`, `appData`, `clickInfo`) are forwarded as extras into the app's own launcher
and its own push handler — this is exactly the intended deeplink-on-tap feature. The only genuine exposure is that these
extras could be attacker-supplied **if** the receiver is externally reachable, which is fully closed by Finding 1
(`exported="false"`).

**Recommendation — no code change required for this finding; addressed by Finding 1.**

---

## Finding 4 — `addJavascriptInterface` + `setJavaScriptEnabled(true)`

**Flagged in:** `BKCustomWebActivity` (`addJavascriptInterface` + `setJavaScriptEnabled(true)`) and
`BKMiniGamesWebActivity` (`addJavascriptInterface`).

**Business justification.** These WebViews render Upshot's interactive campaign content — custom HTML actions and
mini-games (spin-the-wheel, trivia). The JavaScript↔native bridge (`AndroidHandler`, exposing `@JavascriptInterface`
methods `performAction` and `getPayload`) is essential to the feature: it hands the game/campaign payload to the web
content and receives game events, response uploads, rewards, deeplink callbacks, share requests and skip/close events
back from it. JavaScript must be enabled for this content to function. This is core product functionality, not
incidental or debug code.

**Why it is safe under normal operation.**

- **Operator-configured content.** The loaded URL / HTML is defined by an authenticated, privileged dashboard operator
  (the brand's campaign admins) and delivered via the Upshot backend (`source_url` / `url` / `htmlContents` parsed in
  `BKParseMiniGamesActionJson` and `BKParseCustomActionJson`). For the Custom Action feature the operator supplies an
  arbitrary URL in the dashboard, which the WebView then loads. It is a trusted first-party configuration decision — not
  end-user or unauthenticated third-party input. Note: because the operator can point Custom Action at any URL, the
  effective origin is whatever they configure (not restricted to Upshot-owned domains).
- **No legacy RCE.** `minSdkVersion = 24` (≥ 17), so the historical `addJavascriptInterface` reflection RCE does not
  apply; only methods annotated `@JavascriptInterface` are reachable from JS.
- **Bounded bridge surface.** The exposed methods perform a fixed set of campaign operations (create event, upload
  response, grant reward, deeplink callback, share an image via the system chooser, skip/close). None expose arbitrary
  filesystem/system access or return sensitive device identifiers.

**Residual risk (disclosed for completeness).** `CustomWebViewClient.shouldOverrideUrlLoading` loads *any* non-`bksdk`
URL back into the **same** JS-bridge-enabled WebView (`view.loadUrl(url)`), with no explicit HTTPS enforcement. Since the
Custom Action URL is operator-configured, the trust boundary is the dashboard operator; the residual concern is limited
to (a) an operator configuring a cleartext/`http` URL that could be tampered with in transit (MITM), or (b) the
configured page navigating onward to a compromised origin — in either case that origin would inherit access to the
`AndroidHandler` bridge.

**Recommendation.** Safe to keep as-is for operator-configured HTTPS content. As defense-in-depth hardening (no
functional change), consider:

1. Enforce HTTPS for the configured URL (reject/upgrade cleartext).
2. Scope the JS bridge to the **operator-configured campaign origin** in `shouldOverrideUrlLoading`; route any onward
   navigation to a different origin out to the system browser (Chrome Custom Tabs / `Intent.ACTION_VIEW`) instead of the
   bridge-enabled WebView. (Do **not** hard-restrict to Upshot-owned domains — that would break Custom Action, which is
   designed to load operator-supplied URLs.)
3. Explicitly disable file access on these WebViews: `settings.setAllowFileAccess(false)` (and keep
   `setAllowFileAccessFromFileURLs` / `setAllowUniversalAccessFromFileURLs` disabled).

These reduce the residual bridge-exposure risk while keeping the feature intact.

---

## Conclusion

- **Findings 1 & 2** are legitimate SDK behaviors that were over-exported in the integration manifest. Recommendation:
  set `android:exported="false"` on both components (keeping the `MESSAGING_EVENT` filter on the service).
- **Finding 3** is a false positive for intent redirection; the launched component is always the app's own launcher, and
  the only data-injection concern is closed by Finding 1.
- **Finding 4** is a justified, essential feature operating on operator-configured content (Custom Action) and is safe under normal use;
  optional WebView hardening is available as defense-in-depth.
