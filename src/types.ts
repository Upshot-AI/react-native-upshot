import type { UpshotEvents, UpshotWebScreen } from './constants';

export type JsonValue =
  | string
  | number
  | boolean
  | null
  | JsonValue[]
  | { [key: string]: JsonValue };

export type JsonObject = { [key: string]: JsonValue };

export interface UpshotInitOptionsConfig {
  bkApplicationID: string;
  bkApplicationOwnerID: string;
  /**
   * @deprecated Ignored: the SDK no longer captures location. Call `Upshot.setLocation()`.
   */
  bkFetchLocation?: boolean;
  bkExceptionHandler?: boolean;
  /** Android only. */
  bkStorageAppMemory?: boolean;
  /** Required for Lite app IDs. */
  appuid?: string;
}

/**
 * Predefined profile keys. Any other key is sent to Upshot as a custom
 * attribute ("others"); nested objects and arrays are supported.
 */
export interface UpshotUserProfile {
  firstName?: string;
  middleName?: string;
  lastName?: string;
  userName?: string;
  email?: string;
  phone?: string;
  language?: string;
  localeCode?: string;
  occupation?: string;
  qualification?: string;
  age?: number;
  /** One of `UpshotGender`. */
  gender?: number;
  /** One of `UpshotMaritalStatus`. */
  maritalStatus?: number;
  year?: number;
  month?: number;
  day?: number;
  /** Set with `lng`. Prefer `Upshot.setLocation`, which also takes city, state and country. */
  lat?: number;
  lng?: number;
  appuID?: string;
  facebookID?: string;
  twitterID?: string;
  foursquareID?: string;
  linkedinID?: string;
  googleplusID?: string;
  enterpriseUID?: string;
  advertisingID?: string;
  instagramID?: string;
  pinterest?: string;
  /** Push token. Prefer `sendDeviceToken`. */
  token?: string;
  email_opt?: number;
  sms_opt?: number;
  push_opt?: number;
  data_opt?: number;
  ip_opt?: number;
  processing_opt?: number;
  pushOptIn?: number;
  [custom: string]: JsonValue | undefined;
}

export interface UpshotNotificationListOptions {
  /** Page size. */
  limit: number;
  /** `false` fetches from the start, `true` fetches the next page. */
  loadMore?: boolean;
  /** Only notifications from the last N days: 1 to 90. Default 10. */
  fromLastDays?: number;
  filter?: 'all' | 'read' | 'unread';
  search?: string;
}

export interface UpshotReadStatusResponse {
  status: boolean;
  error: string;
}

export type UpshotWebScreenName =
  (typeof UpshotWebScreen)[keyof typeof UpshotWebScreen];

export interface UpshotEventPayloads {
  [UpshotEvents.AuthStatus]: { status: boolean; error: string };
  [UpshotEvents.ActivityWillAppear]: { activityType: number };
  [UpshotEvents.ActivityDidAppear]: { activityType: number };
  [UpshotEvents.ActivityDidDismiss]: { activityType: number };
  [UpshotEvents.ActivitySkip]: { activityType: number };
  [UpshotEvents.ActivityError]: {
    /** One of `UpshotActivityErrorCode`; a platform may report codes not listed there. */
    code: number;
    /** Readable reason. */
    error: string;
    /** The activity's type, or the requested one when nothing matched (`any` for a request by id). */
    activityType: number;
    tag: string | null;
    /** activityId + campaignId, when known. */
    activityId: string | null;
  };
  /**
   * Redirection: `{ deepLink }` or `{ deepLink_keyValue }` (an object).
   * Callback actions: the campaign's callback data.
   */
  [UpshotEvents.DeepLink]: JsonObject & { activityType?: number };
  [UpshotEvents.CampaignDetailsLoaded]: Record<string, never>;
  [UpshotEvents.PushToken]: { token: string };
  [UpshotEvents.PushPayload]: { payload: JsonObject };
  [UpshotEvents.OnPushClickInfo]: { payload: JsonObject };
  [UpshotEvents.WebScreenDidAppear]: { screen: UpshotWebScreenName };
  [UpshotEvents.WebScreenDidDismiss]: { screen: UpshotWebScreenName };
  [UpshotEvents.WebScreenAction]: {
    screen: UpshotWebScreenName;
    action: string;
    payload: JsonObject | null;
  };
}

export type UpshotEventName = keyof UpshotEventPayloads;
