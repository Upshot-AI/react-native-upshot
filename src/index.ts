import { NativeEventEmitter, Platform } from 'react-native';
import type { EmitterSubscription } from 'react-native';
import NativeUpshot from './NativeUpshot';
import type { Spec } from './NativeUpshot';
import {
  UpshotActivityErrorCode,
  UpshotActivityType,
  UpshotAttribution,
  UpshotEvents,
  UpshotGender,
  UpshotInitOptions,
  UpshotMaritalStatus,
  UpshotRewardHistory,
  UpshotWebScreen,
} from './constants';
import type {
  JsonObject,
  UpshotEventName,
  UpshotEventPayloads,
  UpshotInitOptionsConfig,
  UpshotNotificationListOptions,
  UpshotReadStatusResponse,
  UpshotUserProfile,
} from './types';

const LINKING_ERROR =
  "The package 'react-native-upshotsdk' doesn't seem to be linked. Make sure: \n\n" +
  Platform.select({ ios: "- You have run 'pod install'\n", default: '' }) +
  '- You rebuilt the app after installing the package\n';

const Native: Spec =
  NativeUpshot ??
  (new Proxy(
    {},
    {
      get() {
        throw new Error(LINKING_ERROR);
      },
    }
  ) as Spec);

const emitter = NativeUpshot ? new NativeEventEmitter(NativeUpshot) : null;

type Callback<T> = (value: T) => void;
type ErrorCallback = (error: string) => void;

const warned = new Set<string>();
function warnDeprecated(name: string, replacement: string) {
  if (__DEV__ && !warned.has(name)) {
    warned.add(name);
    console.warn(`[Upshot] ${name}: ${replacement}`);
  }
}

function toObject<T extends object>(value: T | string | null | undefined): T {
  if (typeof value === 'string') {
    try {
      return JSON.parse(value) as T;
    } catch {
      return {} as T;
    }
  }
  return (value ?? {}) as T;
}

function errorMessage(error: unknown): string {
  if (error instanceof Error) return error.message;
  return String(error);
}

/**
 * Lets the pre-1.0 callback signatures keep working on top of the Promise API.
 * `stringify` re-creates the old contract where the callback got a JSON string.
 */
function withCallbacks<T>(
  name: string,
  promise: Promise<T>,
  onSuccess?: Callback<any>,
  onError?: ErrorCallback,
  stringify = false
): Promise<T> {
  if (typeof onSuccess !== 'function') {
    return promise;
  }
  warnDeprecated(name, 'callbacks are deprecated, use the returned Promise.');
  promise.then(
    (result) => onSuccess(stringify ? JSON.stringify(result) : result),
    (error) => onError?.(errorMessage(error))
  );
  return promise.catch(() => undefined as T);
}

const Upshot = {
  /* Initialisation */

  /**
   * Initialise Upshot. The result is delivered through the `UpshotAuthStatus` event.
   * Calling again with a different `appuid` re-initialises the SDK.
   */
  initializeUpshotUsingOptions(options: UpshotInitOptionsConfig | string): void {
    const initOptions = { ...toObject<UpshotInitOptionsConfig>(options) };
    if ('bkFetchLocation' in initOptions) {
      warnDeprecated(
        'bkFetchLocation',
        'ignored, the SDK no longer captures location. Call Upshot.setLocation().'
      );
      delete initOptions.bkFetchLocation;
    }
    Native.initializeUpshotUsingOptions(initOptions);
  },

  /** Initialise Upshot from the bundled `UpshotConfig.json`. */
  initializeUpshot(): void {
    Native.initializeUpshot();
  },

  terminate(): void {
    Native.terminate();
  },

  /** @param interval seconds, between 10 and 120. */
  setDispatchInterval(interval: number): void {
    Native.setDispatchInterval(interval);
  },

  /**
   * Inactivity window after which a backgrounded session expires.
   * @param milliseconds clamped to 30 000–1 800 000; default 30 000.
   */
  setSessionTimeout(milliseconds: number): void {
    Native.setSessionTimeout(milliseconds);
  },

  isAuthenticated(): Promise<boolean> {
    return Native.isAuthenticated();
  },

  /** Clears all locally stored Upshot data. */
  resetData(): void {
    Native.resetData();
  },

  /* Events */

  createPageViewEvent(
    screenName: string,
    callback?: Callback<string | null>
  ): Promise<string | null> {
    return withCallbacks(
      'createPageViewEvent',
      Native.createPageViewEvent(screenName),
      callback
    );
  },

  createCustomEvent(
    eventName: string,
    payload: JsonObject | string,
    isTimed: boolean = false,
    callback?: Callback<string | null>
  ): Promise<string | null> {
    return withCallbacks(
      'createCustomEvent',
      Native.createCustomEvent(eventName, toObject(payload), isTimed),
      callback
    );
  },

  setValueAndClose(payload: JsonObject | string, eventId: string): void {
    Native.setValueAndClose(toObject(payload), eventId);
  },

  closeEventForId(eventId: string): void {
    Native.closeEventForId(eventId);
  },

  dispatchEventsWithTimedEvents(
    timed: boolean,
    callback?: Callback<boolean>
  ): Promise<boolean> {
    return withCallbacks(
      'dispatchEventsWithTimedEvents',
      Native.dispatchEventsWithTimedEvents(timed),
      callback
    );
  },

  createLocationEvent(latitude: number | string, longitude: number | string): void {
    Native.createLocationEvent(Number(latitude), Number(longitude));
  },

  createAttributionEvent(
    payload: JsonObject | string,
    callback?: Callback<string | null>
  ): Promise<string | null> {
    return withCallbacks(
      'createAttributionEvent',
      Native.createAttributionEvent(toObject(payload)),
      callback
    );
  },

  /* User profile */

  setUserProfile(
    profile: UpshotUserProfile | string,
    callback?: Callback<boolean>
  ): Promise<boolean> {
    return withCallbacks(
      'setUserProfile',
      Native.setUserProfile(toObject(profile)),
      callback
    );
  },

  /**
   * Sets the user's location on their profile. The SDK never captures location itself.
   *
   * Held in memory only, so call it on every launch. It may be called before
   * initialisation; the profile is updated once authentication completes, then
   * again only when the value changes. Latitude must be in [-90, 90] and
   * longitude in [-180, 180]; invalid values are ignored. This does not fire a
   * rules / geofence event: use `createLocationEvent` for that.
   */
  setLocation(
    latitude: number,
    longitude: number,
    city?: string | null,
    state?: string | null,
    country?: string | null
  ): void {
    Native.setLocation(
      Number(latitude),
      Number(longitude),
      city ?? null,
      state ?? null,
      country ?? null
    );
  },

  getUserDetails(callback?: Callback<string>): Promise<JsonObject> {
    return withCallbacks(
      'getUserDetails',
      Native.getUserDetails() as Promise<JsonObject>,
      callback,
      undefined,
      true
    );
  },

  getUserId(callback?: Callback<string>): Promise<string> {
    return withCallbacks('getUserId', Native.getUserId(), callback);
  },

  getSDKVersion(callback?: Callback<string>): Promise<string> {
    return withCallbacks('getSDKVersion', Native.getSDKVersion(), callback);
  },

  /**
   * Disables (GDPR delete) the current user. Resolves to `false` when the request failed or,
   * on Android, when the SDK is not authenticated yet.
   */
  disableUser(callback?: Callback<boolean>): Promise<boolean> {
    return withCallbacks('disableUser', Native.disableUser(), callback);
  },

  /* Activities */

  /** @param type one of `UpshotActivityType`. */
  showActivityWithType(type: number, tag: string = ''): void {
    Native.showActivityWithType(type, tag ?? '');
  },

  showActivityWithId(activityId: string): void {
    Native.showActivityWithId(activityId);
  },

  showInteractiveTutorial(tag: string = ''): void {
    Native.showInteractiveTutorial(tag ?? '');
  },

  /** Android only; a no-op on iOS. */
  removeTutorials(): void {
    Native.removeTutorials();
  },

  /** Funzone list: `{ status, source_url, config, data: [{ name, activities }] }`. */
  fetchInboxInfo(callback?: Callback<string>): Promise<JsonObject> {
    return withCallbacks(
      'fetchInboxInfo',
      Native.fetchInboxInfo() as Promise<JsonObject>,
      callback,
      undefined,
      true
    );
  },

  /** `{ status, source_url, config, data: { active_list, inactive_list } }`. */
  getUserBadges(callback?: Callback<string>): Promise<JsonObject> {
    return withCallbacks(
      'getUserBadges',
      Native.getUserBadges() as Promise<JsonObject>,
      callback,
      undefined,
      true
    );
  },

  /* Web screens: listen to UpshotWebScreenDidAppear / UpshotWebScreenDidDismiss */

  showUserBadgesScreen(): void {
    Native.showUserBadgesScreen();
  },

  showNotificationListScreen(): void {
    Native.showNotificationListScreen();
  },

  showFunzoneScreen(): void {
    Native.showFunzoneScreen();
  },

  /** @deprecated the screen is now server-configured; use `showNotificationListScreen`. */
  showInboxNotificationScreen(_options?: unknown): void {
    warnDeprecated('showInboxNotificationScreen', 'use showNotificationListScreen().');
    Native.showNotificationListScreen();
  },

  /* Push */

  /** Requests notification permission and registers for remote notifications. */
  registerForPush(): void {
    Native.registerForPush();
  },

  sendDeviceToken(token: string): void {
    Native.sendDeviceToken(token);
  },

  /** Reports a push click to Upshot. */
  sendPushDataToUpshot(payload: JsonObject | string): void {
    Native.sendPushDataToUpshot(toObject(payload));
  },

  /** Android only: renders an Upshot push from a data message. */
  displayNotification(payload: JsonObject | string): void {
    Native.displayNotification(toObject(payload));
  },

  /** Last push-click payload (cleared once read), or null. */
  getPushClickPayload(callback?: Callback<string>): Promise<JsonObject | null> {
    return withCallbacks(
      'getPushClickPayload',
      Native.getPushClickPayload() as Promise<JsonObject | null>,
      callback,
      undefined,
      true
    );
  },

  /* Notification list */

  getNotificationList(
    options: UpshotNotificationListOptions | number,
    loadMore?: boolean,
    fromLastDays?: number,
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject[]> {
    const opts: UpshotNotificationListOptions =
      typeof options === 'number'
        ? { limit: options, loadMore, fromLastDays }
        : options;
    return withCallbacks(
      'getNotificationList',
      Native.getNotificationList({
        limit: opts.limit,
        loadMore: opts.loadMore ?? false,
        fromLastDays: opts.fromLastDays ?? 10,
        filter: opts.filter ?? '',
        search: opts.search ?? '',
      }) as Promise<JsonObject[]>,
      successCallback,
      failureCallback,
      true
    );
  },

  /**
   * @param inboxType 1 = in-app only, 2 = push only, 3 = all
   * @param fromLastDays only count notifications from the last N days
   */
  getUnreadNotificationsCount(
    inboxType: number,
    fromLastDays: number,
    callback?: Callback<number>
  ): Promise<number> {
    return withCallbacks(
      'getUnreadNotificationsCount',
      Native.getUnreadNotificationsCount(inboxType, fromLastDays),
      callback
    );
  },

  updateNotificationReadStatus(
    notificationId: string,
    callback?: Callback<string>
  ): Promise<UpshotReadStatusResponse> {
    return withCallbacks(
      'updateNotificationReadStatus',
      Native.updateNotificationReadStatus(
        notificationId
      ) as Promise<UpshotReadStatusResponse>,
      callback,
      undefined,
      true
    );
  },

  /* Streaks & rewards */

  /** `{ streakData: [...] }` */
  getStreaksData(
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return withCallbacks(
      'getStreaksData',
      Native.getStreaksData() as Promise<JsonObject>,
      successCallback,
      failureCallback,
      true
    );
  },

  getRewardsList(
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return withCallbacks(
      'getRewardsList',
      Native.getRewardsList() as Promise<JsonObject>,
      successCallback,
      failureCallback,
      true
    );
  },

  /** @param historyType one of `UpshotRewardHistory`. */
  getRewardHistoryForProgram(
    programId: string,
    historyType: number,
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return withCallbacks(
      'getRewardHistoryForProgram',
      Native.getRewardHistoryForProgram(programId, historyType) as Promise<JsonObject>,
      successCallback,
      failureCallback,
      true
    );
  },

  getRewardRulesForProgram(
    programId: string,
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return withCallbacks(
      'getRewardRulesForProgram',
      Native.getRewardRulesForProgram(programId) as Promise<JsonObject>,
      successCallback,
      failureCallback,
      true
    );
  },

  /** @deprecated use `getRewardRulesForProgram`. */
  getRewardRulesforProgram(
    programId: string,
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return Upshot.getRewardRulesForProgram(programId, successCallback, failureCallback);
  },

  redeemRewardsForProgram(
    programId: string,
    transactionValue: number,
    redeemValue: number,
    tag: string,
    successCallback?: Callback<string>,
    failureCallback?: ErrorCallback
  ): Promise<JsonObject> {
    return withCallbacks(
      'redeemRewardsForProgram',
      Native.redeemRewardsForProgram(
        programId,
        transactionValue,
        redeemValue,
        tag
      ) as Promise<JsonObject>,
      successCallback,
      failureCallback,
      true
    );
  },

  /* Event listeners */

  addListener<E extends UpshotEventName>(
    eventName: E,
    handler: (event: UpshotEventPayloads[E]) => void
  ): EmitterSubscription | undefined {
    return emitter?.addListener(eventName, handler);
  },

  /** Removes every listener for `eventName`. Prefer `subscription.remove()`. */
  removeEventListener(eventName: UpshotEventName): void {
    emitter?.removeAllListeners(eventName);
  },
};

export {
  UpshotActivityErrorCode,
  UpshotActivityType,
  UpshotAttribution,
  UpshotEvents,
  UpshotGender,
  UpshotInitOptions,
  UpshotMaritalStatus,
  UpshotRewardHistory,
  UpshotWebScreen,
};
// Listed explicitly: `export type *` needs TypeScript 5.0; this keeps older TypeScript working.
export type {
  JsonValue,
  JsonObject,
  UpshotInitOptionsConfig,
  UpshotUserProfile,
  UpshotNotificationListOptions,
  UpshotReadStatusResponse,
  UpshotWebScreenName,
  UpshotEventPayloads,
  UpshotEventName,
} from './types';
export default Upshot;
