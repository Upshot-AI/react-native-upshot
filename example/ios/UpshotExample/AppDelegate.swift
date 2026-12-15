import UIKit
import UserNotifications

// React Native itself starts in SceneDelegate. The AppDelegate only wires push notifications
// to the Upshot plugin (UpshotUtility, exposed through UpshotExample-Bridging-Header.h).
@main
class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate {
  func application(
    _ application: UIApplication,
    didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
  ) -> Bool {
    // Must be set before this method returns: iOS delivers a tap that launches the app from a
    // killed state only to a delegate that is already set. Upshot.registerForPush() runs from JS,
    // which is too late for that tap.
    UNUserNotificationCenter.current().delegate = self
    return true
  }

  // MARK: Device token

  func application(
    _ application: UIApplication,
    didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
  ) {
    // Sent to Upshot and emitted to JS as UpshotPushToken.
    UpshotUtility.shared().applicationDidRegister(deviceToken: deviceToken)
  }

  func application(
    _ application: UIApplication,
    didFailToRegisterForRemoteNotificationsWithError error: Error
  ) {
    NSLog("[UpshotExample] Push registration failed: %@", error.localizedDescription)
  }

  // MARK: UNUserNotificationCenterDelegate

  // A notification tap, in any app state. Emitted to JS as UpshotPushPayload (and
  // UpshotOnPushClickInfo for deep links), and reported to Upshot once the SDK has authenticated.
  func userNotificationCenter(
    _ center: UNUserNotificationCenter,
    didReceive response: UNNotificationResponse,
    withCompletionHandler completionHandler: @escaping () -> Void
  ) {
    UpshotUtility.shared().didReceivePushNotification(
      userInfo: response.notification.request.content.userInfo
    )
    completionHandler()
  }

  // Without this, iOS does not show notifications while the app is in the foreground.
  func userNotificationCenter(
    _ center: UNUserNotificationCenter,
    willPresent notification: UNNotification,
    withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
  ) {
    completionHandler([.banner, .list, .sound, .badge])
  }
}
