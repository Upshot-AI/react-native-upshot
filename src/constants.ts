/**
 * Activity types understood by the native SDKs. The server may deliver types
 * newer than this list; request those with `any` and a tag. Android reports
 * types it has no constant for as `generic` (-2), iOS reports the raw value.
 */
export const UpshotActivityType = {
  any: -1,
  generic: -2,
  survey: 0,
  rating: 1,
  opinionPoll: 5,
  tutorials: 7,
  inAppMessage: 8,
  badges: 9,
  screenTips: 10,
  trivia: 11,
  webComponent: 12,
  /** @deprecated use `webComponent` */
  customActions: 12,
  miniGame: 13,
  scratchCard: 19,
} as const;

export const UpshotGender = {
  male: 1,
  female: 2,
  other: 3,
  reset: 4,
} as const;

export const UpshotMaritalStatus = {
  single: 1,
  engaged: 2,
  married: 3,
  widow: 4,
  divorced: 5,
  /** @deprecated use `reset` */
  Reset: 6,
  reset: 6,
} as const;

export const UpshotRewardHistory = {
  entire: 0,
  earn: 1,
  expiry: 2,
  redeem: 3,
  negative: 4,
} as const;

/**
 * `code` values of the `UpshotActivityError` event. Shared values mean the same thing on
 * iOS and Android; some codes are reported by one platform only.
 */
export const UpshotActivityErrorCode = {
  notFound: -1,
  alreadyResponded: -2,
  /** Android only. */
  alreadySkipped: -3,
  alreadyShowing: -4,
  shownThisSession: -5,
  /** Android only. */
  expired: -6,
  /** Android only. */
  targetingNotMatched: -7,
  loadFailed: -8,
  /** Android only. */
  appInBackground: -9,
  /** iOS only. */
  notAuthenticated: -10,
} as const;

/** Keys accepted by `initializeUpshotUsingOptions`. */
export const UpshotInitOptions = {
  AppId: 'bkApplicationID',
  OwnerId: 'bkApplicationOwnerID',
  /** Android only. */
  ExternalStorage: 'bkStorageAppMemory',
  /** @deprecated Ignored: the SDK no longer captures location. Call `Upshot.setLocation()`. */
  EnableLocation: 'bkFetchLocation',
  EnableCrashLog: 'bkExceptionHandler',
  AppuId: 'appuid',
} as const;

export const UpshotAttribution = {
  Source: 'attributionSource',
  UTMSource: 'utm_source',
  UTMMedium: 'utm_medium',
  UTMCampaign: 'utm_campaign',
} as const;

export const UpshotWebScreen = {
  userBadges: 'userBadges',
  notificationList: 'notificationList',
  funzone: 'funzone',
} as const;

/** Every event emitted through `Upshot.addListener`. */
export const UpshotEvents = {
  AuthStatus: 'UpshotAuthStatus',
  ActivityWillAppear: 'UpshotActivityWillAppear',
  ActivityDidAppear: 'UpshotActivityDidAppear',
  ActivityDidDismiss: 'UpshotActivityDidDismiss',
  ActivitySkip: 'UpshotActivitySkip',
  ActivityError: 'UpshotActivityError',
  DeepLink: 'UpshotDeepLink',
  CampaignDetailsLoaded: 'UpshotCampaignDetailsLoaded',
  PushToken: 'UpshotPushToken',
  PushPayload: 'UpshotPushPayload',
  OnPushClickInfo: 'UpshotOnPushClickInfo',
  WebScreenDidAppear: 'UpshotWebScreenDidAppear',
  WebScreenDidDismiss: 'UpshotWebScreenDidDismiss',
  /** Android only: actions reported by the badges / funzone web screens. */
  WebScreenAction: 'UpshotWebScreenAction',
} as const;
