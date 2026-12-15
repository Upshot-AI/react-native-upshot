# Upshot SDK — Security Assessment Response

**To:** Information Security Team
**From:** Upshot (SDK Vendor)
**Product:** Upshot React Native SDK (`react-native-upshot`) and bundled Upshot Android SDK (BrandKinesis)
**Date:** 01 July 2026
**Classification:** Confidential — for the recipient's security team

---

## 1. Purpose

This document responds to the findings raised by your security team following a static analysis of the application
that integrates the Upshot SDK. We have reviewed each finding against the SDK source code and provide below, for every
item: the intended purpose (business justification), our risk assessment, and the recommended action.

We appreciate the review. In summary, **none of the findings represent an exploitable vulnerability in the Upshot SDK
as shipped.** Two findings relate to Android manifest settings applied during app integration and can be tightened by a
one-line configuration change in the host application; one is a false positive; and one is an essential, safely
implemented product capability.

---

## 2. Summary of findings

| # | Finding | Location | Assessment | Recommended action |
|---|---------|----------|------------|--------------------|
| 1 | Exported broadcast receiver `UpshotPushAction` | Host app `AndroidManifest.xml` | Legitimate function; export not required | Set `android:exported="false"` in the app manifest |
| 2 | Exported service `UpshotFirebaseMessagingService` | Host app `AndroidManifest.xml` | Firebase-required component; export not required | Set `android:exported="false"`; retain the Firebase intent-filter |
| 3 | `getStringExtra()` used in `startActivity()` | `UpshotPushAction` | **False positive** for intent redirection | No action required |
| 4 | `addJavascriptInterface()` / JavaScript enabled | `BKCustomWebActivity`, `BKMiniGamesWebActivity` | Essential feature; content is defined by an authenticated operator in the Upshot dashboard | No action required; optional hardening on roadmap |

**Important context:** The `receiver` and `service` declarations flagged in items 1 and 2 are **not compiled into the
Upshot SDK**. The SDK library manifest ships empty; these entries are added to the **host application's** manifest
during integration, following Upshot's setup guide. They are therefore fully within the integrating application's
control and can be adjusted without any dependency on Upshot.

---

## 3. Detailed responses

### Finding 1 — Exported broadcast receiver `UpshotPushAction`

**Function.** `UpshotPushAction` is the handler invoked when a user taps an Upshot push notification. On tap it reads the
campaign payload from the notification, forwards it to the application layer, and opens the application's own launcher
activity so the user can be routed to the intended screen (deep-linking). This is standard, required push-notification
behaviour.

**Risk assessment.** The component is triggered exclusively by the SDK's own notification `PendingIntent`. A
`PendingIntent` executes with the identity of the issuing application regardless of whether the target component is
exported, so the notification flow does not depend on the `exported` attribute. Exporting the receiver is therefore
unnecessary. We note that the activity launched by this receiver is always the host application's **own** launcher
component (it is resolved from the application's own package name and cannot be redirected to any other component or
application); the only theoretical concern of an exported receiver is that a co-installed application could deliver
crafted payload data, which is eliminated by the recommendation below.

**Recommended action.** Set `android:exported="false"` on the `UpshotPushAction` receiver in the application manifest.
Notification tap handling and deep-linking continue to function unchanged. Upshot is updating its integration guide and
sample application to specify `exported="false"` as the default.

### Finding 2 — Exported service `UpshotFirebaseMessagingService`

**Function.** This is the standard Firebase Cloud Messaging (FCM) service used to receive the device push token and
incoming push messages. The `com.google.firebase.MESSAGING_EVENT` intent-filter is **required** by the Firebase SDK to
locate and dispatch messages to this service and must be retained.

**Risk assessment.** FCM message delivery does not require the service to be exported to other applications; Google's own
reference implementation declares the Firebase messaging service with `android:exported="false"`. The current
`exported="true"` value provides no functional benefit and can be tightened.

**Recommended action.** Set `android:exported="false"` on `UpshotFirebaseMessagingService`, while **retaining** the
`com.google.firebase.MESSAGING_EVENT` intent-filter. Push delivery is unaffected.

### Finding 3 — `getStringExtra()` used in `startActivity()` (potential intent redirection)

**Assessment: false positive.** This is part of the same notification-tap flow as Finding 1. The `startActivity()` call
always targets the host application's **own launcher activity**, resolved from the application's own package name. It is
not — and cannot be — redirected to an arbitrary or externally supplied component, so the "intent redirection" condition
does not apply. The string values read from the intent are the campaign/deep-link payload passed into the application's
own handler, which is the intended behaviour. Any residual concern about the origin of that data is fully addressed by
applying Finding 1 (`exported="false"`).

**Recommended action.** None required.

### Finding 4 — `addJavascriptInterface()` and JavaScript enabled in WebViews

**Function.** These WebViews render Upshot's interactive campaign experiences — including the **Custom Action** feature,
in which an authorised operator configures, through the Upshot dashboard, the URL or HTML content to be displayed — as
well as in-app mini-games (for example spin-the-wheel and trivia). The JavaScript-to-native interface is essential to the
feature: it
passes the campaign/game data to the web content and receives well-defined callbacks back (campaign events, response
submissions, rewards, deep-link callbacks, content sharing, and close/skip actions). JavaScript must be enabled for this
content to run.

**Risk assessment — implemented safely.**

- **Operator-controlled content.** The content displayed is defined by an authenticated, privileged operator in the
  Upshot dashboard — your own campaign administrators. For the Custom Action feature, that operator specifies the URL (or
  HTML) to load. The content is therefore governed by a trusted, authenticated first-party role, not by end users or
  unauthenticated third parties; choosing what to display is a deliberate configuration decision by the brand, equivalent
  to the brand deciding what to render inside its own application.
- **No legacy vulnerability.** The SDK targets a minimum Android API level of 24. The historical
  `addJavascriptInterface` vulnerability (applicable to Android below API 17) does not apply, and the platform enforces
  that only methods explicitly annotated `@JavascriptInterface` are reachable from JavaScript.
- **Constrained interface.** The exposed methods perform a fixed, limited set of campaign operations. They do not expose
  file-system or arbitrary system access, and they do not return device identifiers or other sensitive data.

**Recommended action.** No action is required for correct and secure operation. Because the Custom Action URL is
operator-configured, we recommend operators configure only HTTPS URLs they own or trust. As part of ongoing
defense-in-depth, Upshot's product roadmap includes optional WebView hardening — enforcing HTTPS for the configured URL,
scoping the JavaScript bridge to the configured campaign origin (routing any outbound navigation to the system browser),
and explicitly disabling WebView file access. These are enhancements, not remediations of an exploitable condition, and
will be delivered in a future SDK release.

---

## 4. Conclusion

- The Upshot SDK contains **no exploitable vulnerability** among the reported findings.
- Findings 1 and 2 are Android manifest configuration values in the **host application** and can be tightened
  immediately by setting `android:exported="false"` (retaining the Firebase intent-filter for Finding 2), with no impact
  on functionality. Upshot is updating its integration documentation accordingly.
- Finding 3 is a false positive; the launched component is always the application's own activity.
- Finding 4 is an essential product capability; the content is defined by authenticated dashboard operators (your own
  campaign administrators), the exposed JavaScript bridge is bounded, and the SDK runs on a modern Android baseline.
  Optional hardening is planned as defense-in-depth.

We are happy to provide any further detail your team requires, including a walkthrough of the relevant source paths.
