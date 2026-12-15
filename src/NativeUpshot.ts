import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';

/**
 * Codegen spec for the Upshot native module.
 *
 * The same module name ("UpshotReact") is used by the legacy bridge module, so
 * this spec works on both the old and the New Architecture. Keep it in sync with
 * android/src/{newarch,oldarch}/.../UpshotModule.java and ios/UpshotReact.mm.
 */
export interface Spec extends TurboModule {
  // Initialisation
  initializeUpshotUsingOptions(options: Object): void;
  initializeUpshot(): void;
  terminate(): void;
  setDispatchInterval(seconds: number): void;
  setSessionTimeout(milliseconds: number): void;
  isAuthenticated(): Promise<boolean>;
  resetData(): void;

  // Events
  createPageViewEvent(screenName: string): Promise<string | null>;
  createCustomEvent(
    eventName: string,
    payload: Object,
    isTimed: boolean
  ): Promise<string | null>;
  setValueAndClose(payload: Object, eventId: string): void;
  closeEventForId(eventId: string): void;
  dispatchEventsWithTimedEvents(timed: boolean): Promise<boolean>;
  createLocationEvent(latitude: number, longitude: number): void;
  createAttributionEvent(payload: Object): Promise<string | null>;

  // User profile
  setUserProfile(profile: Object): Promise<boolean>;
  setLocation(
    latitude: number,
    longitude: number,
    city: string | null,
    state: string | null,
    country: string | null
  ): void;
  getUserDetails(): Promise<Object>;
  getUserId(): Promise<string>;
  getSDKVersion(): Promise<string>;
  disableUser(): Promise<boolean>;

  // Activities
  showActivityWithType(type: number, tag: string): void;
  showActivityWithId(activityId: string): void;
  showInteractiveTutorial(tag: string): void;
  removeTutorials(): void;
  fetchInboxInfo(): Promise<Object>;
  getUserBadges(): Promise<Object>;

  // Web screens
  showUserBadgesScreen(): void;
  showNotificationListScreen(): void;
  showFunzoneScreen(): void;

  // Push
  registerForPush(): void;
  sendDeviceToken(token: string): void;
  sendPushDataToUpshot(payload: Object): void;
  displayNotification(payload: Object): void;
  getPushClickPayload(): Promise<Object | null>;

  // Notification list
  getNotificationList(options: Object): Promise<Array<Object>>;
  getUnreadNotificationsCount(
    inboxType: number,
    fromLastDays: number
  ): Promise<number>;
  updateNotificationReadStatus(notificationId: string): Promise<Object>;

  // Streaks & rewards
  getStreaksData(): Promise<Object>;
  getRewardsList(): Promise<Object>;
  getRewardHistoryForProgram(
    programId: string,
    historyType: number
  ): Promise<Object>;
  getRewardRulesForProgram(programId: string): Promise<Object>;
  redeemRewardsForProgram(
    programId: string,
    transactionValue: number,
    redeemValue: number,
    tag: string
  ): Promise<Object>;

  // Event emitter plumbing (required by NativeEventEmitter)
  addListener(eventName: string): void;
  removeListeners(count: number): void;
}

export default TurboModuleRegistry.get<Spec>('UpshotReact');
