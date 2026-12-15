//
//  UpshotReact.mm
//  UpshotReact
//
//  Created by Vinod on 07/01/20.
//  Copyright © 2020 [x]cubeLabs. All rights reserved.
//

#import "UpshotReact.h"
#import "UpshotUtility.h"
#import <UserNotifications/UserNotifications.h>

static NSString *const UpshotErrorCode = @"E_UPSHOT";
static const NSUInteger UpshotMaxPendingPerEvent = 20;

static NSString *const EventAuthStatus = @"UpshotAuthStatus";
static NSString *const EventActivityWillAppear = @"UpshotActivityWillAppear";
static NSString *const EventActivityDidAppear = @"UpshotActivityDidAppear";
static NSString *const EventActivityDidDismiss = @"UpshotActivityDidDismiss";
static NSString *const EventActivitySkip = @"UpshotActivitySkip";
static NSString *const EventActivityError = @"UpshotActivityError";
static NSString *const EventDeepLink = @"UpshotDeepLink";
static NSString *const EventCampaignDetailsLoaded = @"UpshotCampaignDetailsLoaded";
static NSString *const EventPushToken = @"UpshotPushToken";
static NSString *const EventPushPayload = @"UpshotPushPayload";
static NSString *const EventPushClickInfo = @"UpshotOnPushClickInfo";
static NSString *const EventWebScreenDidAppear = @"UpshotWebScreenDidAppear";
static NSString *const EventWebScreenDidDismiss = @"UpshotWebScreenDidDismiss";
static NSString *const EventWebScreenAction = @"UpshotWebScreenAction";

@interface UpshotReact () <UpshotUtilityDelegate>
@end

@implementation UpshotReact {
    /// Events raised before JS subscribed to them, delivered on subscription.
    NSMutableDictionary<NSString *, NSMutableArray *> *pendingEvents;
    NSMutableSet<NSString *> *observedEvents;
    NSDictionary *lastPushClickPayload;
    /// Push taps waiting for the SDK's first auth result (see reportPushClickToSDK:).
    NSMutableArray<NSDictionary *> *pendingPushClicks;
}

RCT_EXPORT_MODULE(UpshotReact)

+ (BOOL)requiresMainQueueSetup {
    return YES;
}

- (dispatch_queue_t)methodQueue {
    return dispatch_get_main_queue();
}

- (instancetype)init {
    self = [super init];
    if (self) {
        pendingEvents = [NSMutableDictionary dictionary];
        observedEvents = [NSMutableSet set];
        pendingPushClicks = [NSMutableArray array];
        [UpshotUtility sharedUtility].delegate = self;
        [BrandKinesis sharedInstance].delegate = self;
        [self collectEventsReceivedBeforeInit];
    }
    return self;
}

- (NSArray<NSString *> *)supportedEvents {
    return @[EventAuthStatus,
             EventActivityWillAppear,
             EventActivityDidAppear,
             EventActivityDidDismiss,
             EventActivitySkip,
             EventActivityError,
             EventDeepLink,
             EventCampaignDetailsLoaded,
             EventPushToken,
             EventPushPayload,
             EventPushClickInfo,
             EventWebScreenDidAppear,
             EventWebScreenDidDismiss,
             EventWebScreenAction];
}

#pragma mark - Event delivery

- (void)emit:(NSString *)eventName body:(NSDictionary *)body {
    dispatch_async(dispatch_get_main_queue(), ^{
        id safeBody = [UpshotUtility bridgeSafeValue:body ?: @{}];
        if ([self->observedEvents containsObject:eventName]) {
            [self sendEventWithName:eventName body:safeBody];
            return;
        }
        NSMutableArray *queue = self->pendingEvents[eventName];
        if (queue == nil) {
            queue = [NSMutableArray array];
            self->pendingEvents[eventName] = queue;
        }
        if (queue.count >= UpshotMaxPendingPerEvent) {
            [queue removeObjectAtIndex:0];
        }
        [queue addObject:safeBody];
    });
}

- (void)addListener:(NSString *)eventName {
    [super addListener:eventName];
    dispatch_async(dispatch_get_main_queue(), ^{
        [self->observedEvents addObject:eventName];
        NSArray *pending = [self->pendingEvents[eventName] copy];
        [self->pendingEvents removeObjectForKey:eventName];
        for (id body in pending) {
            [self sendEventWithName:eventName body:body];
        }
    });
}

- (void)removeListeners:(double)count {
    [super removeListeners:count];
}

- (void)stopObserving {
    // All JS listeners are gone (e.g. a reload); they will subscribe again.
    dispatch_async(dispatch_get_main_queue(), ^{
        [self->observedEvents removeAllObjects];
    });
}

- (void)collectEventsReceivedBeforeInit {
    NSString *token = [[UpshotUtility sharedUtility] getDeviceToken];
    if (token.length > 0) {
        [self emit:EventPushToken body:@{@"token": token}];
    }
    for (NSDictionary *payload in [[UpshotUtility sharedUtility] getPushPayloads]) {
        [self didReceivePushPayload:payload];
    }
    [[UpshotUtility sharedUtility] removeAllObjects];
}

#pragma mark - Initialisation

RCT_EXPORT_METHOD(initializeUpshotUsingOptions:(NSDictionary *)options) {
    if (options == nil) {
        return;
    }
    NSMutableDictionary *initOptions = [NSMutableDictionary dictionary];
    if (options[@"bkApplicationID"]) {
        initOptions[BKApplicationID] = options[@"bkApplicationID"];
    }
    if (options[@"bkApplicationOwnerID"]) {
        initOptions[BKApplicationOwnerID] = options[@"bkApplicationOwnerID"];
    }
    // `bkFetchLocation` is ignored: the SDK no longer captures location itself.
    // Pass `lat` / `lng` to setUserProfile instead.
    if (options[@"bkExceptionHandler"]) {
        initOptions[BKExceptionHandler] = @([options[@"bkExceptionHandler"] boolValue]);
    }
    if (options[@"appuid"]) {
        initOptions[BKAppuID] = options[@"appuid"];
    }
    [[BrandKinesis sharedInstance] initializeWithOptions:initOptions delegate:self];
    [[BrandKinesis sharedInstance] setTechnologyType:@"ReactNative"];
}

RCT_EXPORT_METHOD(initializeUpshot) {
    [[BrandKinesis sharedInstance] initializeWithDelegate:self];
    [[BrandKinesis sharedInstance] setTechnologyType:@"ReactNative"];
}

RCT_EXPORT_METHOD(terminate) {
    [[BrandKinesis sharedInstance] terminate];
}

RCT_EXPORT_METHOD(setDispatchInterval:(double)seconds) {
    [BrandKinesis sharedInstance].dispatchInterval = seconds;
}

RCT_EXPORT_METHOD(setSessionTimeout:(double)milliseconds) {
    // JS passes milliseconds (as on Android); the iOS SDK takes seconds.
    [BrandKinesis sharedInstance].sessionTimeout = milliseconds / 1000.0;
}

RCT_EXPORT_METHOD(isAuthenticated:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    resolve(@([BrandKinesis sharedInstance].isAuthenticated));
}

RCT_EXPORT_METHOD(resetData) {
    [[BrandKinesis sharedInstance] resetData];
}

#pragma mark - Events

RCT_EXPORT_METHOD(createPageViewEvent:(NSString *)screenName
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    NSString *eventId = nil;
    if (screenName.length > 0) {
        eventId = [[BrandKinesis sharedInstance] createEvent:BKPageViewNative
                                                      params:@{BKCurrentPage: screenName}
                                                     isTimed:YES];
    }
    resolve(eventId ?: [NSNull null]);
}

RCT_EXPORT_METHOD(createCustomEvent:(NSString *)eventName
                  payload:(NSDictionary *)payload
                  isTimed:(BOOL)isTimed
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    NSString *eventId = nil;
    if (eventName.length > 0) {
        eventId = [[BrandKinesis sharedInstance] createEvent:eventName params:payload isTimed:isTimed];
    }
    resolve(eventId ?: [NSNull null]);
}

RCT_EXPORT_METHOD(setValueAndClose:(NSDictionary *)payload eventId:(NSString *)eventId) {
    if (eventId.length > 0) {
        [[BrandKinesis sharedInstance] setValueAndClose:payload forEvent:eventId];
    }
}

RCT_EXPORT_METHOD(closeEventForId:(NSString *)eventId) {
    if (eventId.length > 0) {
        [[BrandKinesis sharedInstance] closeEventForID:eventId];
    }
}

RCT_EXPORT_METHOD(dispatchEventsWithTimedEvents:(BOOL)timed
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] dispatchEventsWithTimedEvents:timed completionBlock:^(BOOL dispatched) {
        resolve(@(dispatched));
    }];
}

RCT_EXPORT_METHOD(createLocationEvent:(double)latitude longitude:(double)longitude) {
    [[BrandKinesis sharedInstance] createLocationEvent:latitude longitude:longitude];
}

RCT_EXPORT_METHOD(createAttributionEvent:(NSDictionary *)payload
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    NSString *eventId = nil;
    if (payload.count > 0) {
        eventId = [[BrandKinesis sharedInstance] createAttributionEvent:payload];
    }
    resolve(eventId ?: [NSNull null]);
}

#pragma mark - User profile

RCT_EXPORT_METHOD(setUserProfile:(NSDictionary *)profile
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    if (profile.count == 0) {
        resolve(@NO);
        return;
    }
    if (profile[@"lat"] && profile[@"lng"]) {
        // The SDK validates the range and updates the profile location after init.
        [[BrandKinesis sharedInstance] setLocationWithLatitude:[profile[@"lat"] doubleValue]
                                                     longitude:[profile[@"lng"] doubleValue]
                                                          city:nil
                                                         state:nil
                                                       country:nil];
    }
    @try {
        [[self userInfoFromProfile:profile] buildUserInfoWithCompletionBlock:^(BOOL success, NSError *error) {
            resolve(@(success));
        }];
    } @catch (NSException *exception) {
        resolve(@NO);
    }
}

RCT_EXPORT_METHOD(setLocation:(double)latitude
                  longitude:(double)longitude
                  city:(NSString *)city
                  state:(NSString *)state
                  country:(NSString *)country) {
    // The SDK validates the range, trims the strings and pushes the profile once authenticated.
    [[BrandKinesis sharedInstance] setLocationWithLatitude:latitude
                                                 longitude:longitude
                                                      city:city
                                                     state:state
                                                   country:country];
}

RCT_EXPORT_METHOD(getUserDetails:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    // An exception thrown inside a TurboModule method terminates the app, so surface it as a rejection.
    @try {
        [[BrandKinesis sharedInstance] getUserDetails:nil withCompletionBlock:^(NSDictionary *details) {
            resolve([UpshotUtility bridgeSafeValue:details ?: @{}]);
        }];
    } @catch (NSException *exception) {
        reject(UpshotErrorCode, exception.reason ?: @"getUserDetails failed", nil);
    }
}

RCT_EXPORT_METHOD(getUserId:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    resolve([[BrandKinesis sharedInstance] getUserId] ?: @"");
}

RCT_EXPORT_METHOD(getSDKVersion:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    resolve([BrandKinesis sharedInstance].version ?: @"");
}

RCT_EXPORT_METHOD(disableUser:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] disableUser:^(BOOL status, NSError *error) {
        resolve(@(status));
    }];
}

#pragma mark - Activities

RCT_EXPORT_METHOD(showActivityWithType:(double)type tag:(NSString *)tag) {
    [BrandKinesis sharedInstance].delegate = self;
    [[BrandKinesis sharedInstance] showActivityWithType:(BKActivityType)type andTag:tag];
}

RCT_EXPORT_METHOD(showActivityWithId:(NSString *)activityId) {
    if (activityId.length > 0) {
        [BrandKinesis sharedInstance].delegate = self;
        [[BrandKinesis sharedInstance] showActivityWithActivityId:activityId];
    }
}

RCT_EXPORT_METHOD(showInteractiveTutorial:(NSString *)tag) {
    [BrandKinesis sharedInstance].delegate = self;
    [[BrandKinesis sharedInstance] showActivityWithType:BKActivityTypeTutorials andTag:tag];
}

RCT_EXPORT_METHOD(removeTutorials) {
    // Not available in the iOS SDK.
}

RCT_EXPORT_METHOD(fetchInboxInfo:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] fetchInboxInfoWithCompletionBlock:^(NSDictionary *inbox) {
        resolve([UpshotUtility bridgeSafeValue:inbox ?: @{}]);
    }];
}

RCT_EXPORT_METHOD(getUserBadges:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] getUserBadges:^(NSDictionary *badges, NSError *error) {
        resolve([UpshotUtility bridgeSafeValue:badges ?: @{}]);
    }];
}

#pragma mark - Web screens

RCT_EXPORT_METHOD(showUserBadgesScreen) {
    [[BrandKinesis sharedInstance] showUserBadgesScreen:[self webScreenAppearBlock:@"userBadges"]
                                              onDismiss:[self webScreenDismissBlock:@"userBadges"]];
}

RCT_EXPORT_METHOD(showNotificationListScreen) {
    [BrandKinesis sharedInstance].delegate = self;
    [[BrandKinesis sharedInstance] showNotificationListScreen:[self webScreenAppearBlock:@"notificationList"]
                                                    onDismiss:[self webScreenDismissBlock:@"notificationList"]];
}

RCT_EXPORT_METHOD(showFunzoneScreen) {
    [BrandKinesis sharedInstance].delegate = self;
    [[BrandKinesis sharedInstance] showFunzoneScreen:[self webScreenAppearBlock:@"funzone"]
                                           onDismiss:[self webScreenDismissBlock:@"funzone"]];
}

- (BrandKinesisWebScreenDidAppearBlock)webScreenAppearBlock:(NSString *)screen {
    __weak UpshotReact *weakSelf = self;
    return ^{
        [weakSelf emit:EventWebScreenDidAppear body:@{@"screen": screen}];
    };
}

- (BrandKinesisWebScreenDismissBlock)webScreenDismissBlock:(NSString *)screen {
    __weak UpshotReact *weakSelf = self;
    return ^{
        [weakSelf emit:EventWebScreenDidDismiss body:@{@"screen": screen}];
    };
}

#pragma mark - Push

RCT_EXPORT_METHOD(registerForPush) {
    UNUserNotificationCenter *center = [UNUserNotificationCenter currentNotificationCenter];
    UNAuthorizationOptions options = UNAuthorizationOptionAlert | UNAuthorizationOptionBadge | UNAuthorizationOptionSound;
    [center requestAuthorizationWithOptions:options completionHandler:^(BOOL granted, NSError *error) {
        dispatch_async(dispatch_get_main_queue(), ^{
            // Respect a delegate the app (or another library) already installed.
            id appDelegate = [UIApplication sharedApplication].delegate;
            if (granted && center.delegate == nil
                && [appDelegate conformsToProtocol:@protocol(UNUserNotificationCenterDelegate)]) {
                center.delegate = appDelegate;
            }
            [[UIApplication sharedApplication] registerForRemoteNotifications];
        });
    }];
}

RCT_EXPORT_METHOD(sendDeviceToken:(NSString *)token) {
    [self updateDeviceToken:token];
}

RCT_EXPORT_METHOD(sendPushDataToUpshot:(NSDictionary *)payload) {
    if (payload.count > 0) {
        [[BrandKinesis sharedInstance] handlePushNotificationWithParams:payload withCompletionBlock:nil];
    }
}

RCT_EXPORT_METHOD(displayNotification:(NSDictionary *)payload) {
    // Android only. On iOS the system displays remote notifications.
}

RCT_EXPORT_METHOD(getPushClickPayload:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    NSDictionary *payload = lastPushClickPayload;
    lastPushClickPayload = nil;
    resolve(payload ? [UpshotUtility bridgeSafeValue:payload] : [NSNull null]);
}

#pragma mark - Notification list

RCT_EXPORT_METHOD(getNotificationList:(NSDictionary *)options
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    NSInteger limit = options[@"limit"] ? [options[@"limit"] integerValue] : 10;
    BOOL loadMore = [options[@"loadMore"] boolValue];
    NSInteger days = [options[@"fromLastDays"] integerValue];
    NSString *filter = [options[@"filter"] length] > 0 ? options[@"filter"] : nil;
    NSString *search = [options[@"search"] length] > 0 ? options[@"search"] : nil;

    [[BrandKinesis sharedInstance] getNotificationsWith:limit
                                               loadmore:loadMore
                                           fromLastDays:days
                                                 filter:filter
                                                 search:search
                                           onCompletion:^(NSDictionary *response, NSString *errorMessage) {
        if (errorMessage.length > 0) {
            reject(UpshotErrorCode, errorMessage, nil);
            return;
        }
        id data = response[@"data"];
        resolve([data isKindOfClass:[NSArray class]] ? [UpshotUtility bridgeSafeValue:data] : @[]);
    }];
}

RCT_EXPORT_METHOD(getUnreadNotificationsCount:(double)inboxType
                  fromLastDays:(double)fromLastDays
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] getUnreadNotificationsCountWithType:(BKInboxMessageType)inboxType
                                                          fromLastDays:(NSInteger)fromLastDays
                                                          onCompletion:^(NSInteger pushCount) {
        resolve(@(pushCount));
    }];
}

RCT_EXPORT_METHOD(updateNotificationReadStatus:(NSString *)notificationId
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] updatePushNotificationReadStatus:notificationId
                                                       onCompletion:^(BOOL status, NSString *error) {
        resolve(@{@"status": @(status), @"error": error ?: @""});
    }];
}

#pragma mark - Streaks & rewards

RCT_EXPORT_METHOD(getStreaksData:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] getStreaksDataWithCompletionBlock:^(NSDictionary *response, NSString *errorMessage) {
        if (errorMessage.length > 0) {
            reject(UpshotErrorCode, errorMessage, nil);
            return;
        }
        id data = response[@"data"];
        resolve(@{@"streakData": data ? [UpshotUtility bridgeSafeValue:data] : @[]});
    }];
}

- (BrandKinesisRewardsCompletionBlock)rewardsBlockWithResolve:(RCTPromiseResolveBlock)resolve
                                                       reject:(RCTPromiseRejectBlock)reject {
    return ^(NSDictionary *response, NSString *errorMessage) {
        if (errorMessage.length > 0) {
            reject(UpshotErrorCode, errorMessage, nil);
        } else {
            resolve([UpshotUtility bridgeSafeValue:response ?: @{}]);
        }
    };
}

RCT_EXPORT_METHOD(getRewardsList:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    [[BrandKinesis sharedInstance] getRewardsStatusWithCompletionBlock:[self rewardsBlockWithResolve:resolve reject:reject]];
}

RCT_EXPORT_METHOD(getRewardHistoryForProgram:(NSString *)programId
                  historyType:(double)historyType
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    if (programId.length == 0) {
        reject(UpshotErrorCode, @"Invalid Program Id", nil);
        return;
    }
    [[BrandKinesis sharedInstance] getRewardHistoryForProgramId:programId
                                                withHistoryType:(BKRewardHistoryType)historyType
                                            withCompletionBlock:[self rewardsBlockWithResolve:resolve reject:reject]];
}

RCT_EXPORT_METHOD(getRewardRulesForProgram:(NSString *)programId
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    if (programId.length == 0) {
        reject(UpshotErrorCode, @"Invalid Program Id", nil);
        return;
    }
    [[BrandKinesis sharedInstance] getRewardDetailsForProgramId:programId
                                            withCompletionblock:[self rewardsBlockWithResolve:resolve reject:reject]];
}

RCT_EXPORT_METHOD(redeemRewardsForProgram:(NSString *)programId
                  transactionValue:(double)transactionValue
                  redeemValue:(double)redeemValue
                  tag:(NSString *)tag
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject) {
    if (programId.length == 0) {
        reject(UpshotErrorCode, @"Invalid Program Id", nil);
        return;
    }
    [[BrandKinesis sharedInstance] redeemRewardsWithProgramId:programId
                                             transactionValue:(NSInteger)transactionValue
                                                  redeemAmout:(NSInteger)redeemValue
                                                          tag:tag ?: @""
                                          withCompletionblock:[self rewardsBlockWithResolve:resolve reject:reject]];
}

#pragma mark - Helpers

- (void)updateDeviceToken:(NSString *)token {
    if (token.length == 0) {
        return;
    }
    BKUserInfo *userInfo = [[BKUserInfo alloc] init];
    BKExternalId *externalId = [[BKExternalId alloc] init];
    externalId.apnsID = token;
    userInfo.externalId = externalId;
    [userInfo buildUserInfoWithCompletionBlock:nil];
}

- (BKUserInfo *)userInfoFromProfile:(NSDictionary *)profile {
    BKUserInfo *userInfo = [[BKUserInfo alloc] init];
    BKDob *dob = [[BKDob alloc] init];
    BKExternalId *externalId = [[BKExternalId alloc] init];
    NSMutableDictionary *others = [NSMutableDictionary dictionary];
    NSMutableDictionary *remaining = [profile mutableCopy];

    // Location is sent through setLocationWithLatitude: in setUserProfile, not as profile data.
    [remaining removeObjectsForKeys:@[@"lat", @"lng"]];
    if ([profile[@"token"] isKindOfClass:[NSString class]]) {
        externalId.apnsID = profile[@"token"];
        [remaining removeObjectForKey:@"token"];
    }

    NSDictionary<NSString *, NSString *> *optKeys = @{@"email_opt": @"emailOptout",
                                                      @"sms_opt": @"smsOptout",
                                                      @"push_opt": @"pushOptout",
                                                      @"data_opt": @"dataOptout",
                                                      @"ip_opt": @"ipOptout",
                                                      @"processing_opt": @"processingOptout",
                                                      @"pushOptIn": @"notificationStatus"};
    NSSet *enumKeys = [NSSet setWithArray:@[@"gender", @"maritalStatus"]];

    for (NSString *key in remaining) {
        id value = remaining[key];
        if (value == nil || value == [NSNull null]) {
            continue;
        }
        NSString *optProperty = optKeys[key];
        if (optProperty != nil) {
            if ([value isKindOfClass:[NSNumber class]]) {
                [userInfo setValue:@([value intValue]) forKey:optProperty];
            }
            continue;
        }
        NSString *type = [UpshotUtility getInfoTypeForKey:key];
        if ([type isEqualToString:@"BKDob"]) {
            if ([value isKindOfClass:[NSNumber class]]) {
                [dob setValue:value forKey:key];
            }
        } else if ([type isEqualToString:@"BKExternalId"]) {
            [externalId setValue:[value description] forKey:key];
        } else if ([type isEqualToString:@"UserInfo"]) {
            if ([enumKeys containsObject:key]) {
                if ([value isKindOfClass:[NSNumber class]]) {
                    [userInfo setValue:value forKey:key];
                }
            } else if ([key isEqualToString:@"age"]) {
                if ([value isKindOfClass:[NSNumber class]]) {
                    userInfo.age = value;
                }
            } else {
                [userInfo setValue:[value description] forKey:key];
            }
        } else {
            // Custom attributes keep their type (numbers, booleans, nested objects).
            others[key] = value;
        }
    }
    userInfo.others = others;
    userInfo.externalId = externalId;
    userInfo.dateOfBirth = dob;
    return userInfo;
}

#pragma mark - UpshotUtilityDelegate

- (void)didReceivePushPayload:(NSDictionary *)userInfo {
    if (userInfo == nil) {
        return;
    }
    lastPushClickPayload = userInfo;
    [self emit:EventPushPayload body:@{@"payload": userInfo}];
    [self reportPushClickToSDK:userInfo];
}

/// The SDK records a tap ~2 s after this call without waiting for authentication: before auth
/// its requests fail, so the push-linked activity is not shown and the message is not marked
/// read. On a cold start JS has usually not initialised the SDK by then, so hold the tap until
/// the auth result arrives (success or failure), or at most 15 s if the app never initialises.
- (void)reportPushClickToSDK:(NSDictionary *)userInfo {
    dispatch_async(dispatch_get_main_queue(), ^{
        if ([BrandKinesis sharedInstance].isAuthenticated) {
            [self handlePushClick:userInfo];
            return;
        }
        [self->pendingPushClicks addObject:userInfo];
        __weak UpshotReact *weakSelf = self;
        dispatch_after(dispatch_time(DISPATCH_TIME_NOW, (int64_t)(15 * NSEC_PER_SEC)), dispatch_get_main_queue(), ^{
            [weakSelf flushPendingPushClicks];
        });
    });
}

- (void)flushPendingPushClicks {
    dispatch_async(dispatch_get_main_queue(), ^{
        NSArray *clicks = [self->pendingPushClicks copy];
        [self->pendingPushClicks removeAllObjects];
        for (NSDictionary *click in clicks) {
            [self handlePushClick:click];
        }
    });
}

- (void)handlePushClick:(NSDictionary *)userInfo {
    // brandKinesisOnPushClickInfo: goes to the delegate at the time of this call.
    [BrandKinesis sharedInstance].delegate = self;
    [[BrandKinesis sharedInstance] handlePushNotificationWithParams:userInfo withCompletionBlock:nil];
}

- (void)didReceivePushToken:(NSString *)token {
    [self updateDeviceToken:token];
    [self emit:EventPushToken body:@{@"token": token ?: @""}];
}

#pragma mark - BrandKinesisDelegate

- (void)brandKinesisAuthentication:(BrandKinesis *)brandKinesis withStatus:(BOOL)status error:(NSError *)error {
    [self emit:EventAuthStatus body:@{@"status": @(status), @"error": error.localizedDescription ?: @""}];
    // On failure too: the SDK still records what it can, rather than holding the tap until the timeout.
    [self flushPendingPushClicks];
}

- (void)brandKinesisActivity:(BKActivityType)activityType performedActionWithParams:(NSDictionary *)params {
    if (params.count == 0) {
        return;
    }
    NSMutableDictionary *body = [params mutableCopy];
    body[@"activityType"] = @(activityType);
    [self emit:EventDeepLink body:body];
}

- (void)brandkinesisActivityWillAppear:(BrandKinesis *)brandKinesis forActivityType:(BKActivityType)activityType {
    [self emit:EventActivityWillAppear body:@{@"activityType": @(activityType)}];
}

- (void)brandKinesisActivityDidAppear:(BrandKinesis *)brandKinesis forActivityType:(BKActivityType)activityType {
    [self emit:EventActivityDidAppear body:@{@"activityType": @(activityType)}];
}

- (void)brandKinesisActivityDidDismiss:(BrandKinesis *)brandKinesis forActivityType:(BKActivityType)activityType {
    [self emit:EventActivityDidDismiss body:@{@"activityType": @(activityType)}];
}

- (void)brandKinesisActivitySkipped:(BrandKinesis *)brandKinesis forActivityType:(BKActivityType)activityType {
    [self emit:EventActivitySkip body:@{@"activityType": @(activityType)}];
}

// Implementing this replaces brandkinesisErrorLoadingActivity:withError:, which the SDK then no longer calls.
- (void)brandKinesisActivityError:(BrandKinesis *)brandKinesis
                  forActivityType:(BKActivityType)activityType
                        withError:(NSError *)error {
    NSString *tag = error.userInfo[BKActivityErrorTagKey];
    NSString *activityId = error.userInfo[BKActivityErrorActivityIdKey];
    [self emit:EventActivityError body:@{@"code": @(error.code),
                                         @"error": error.localizedDescription ?: @"",
                                         @"activityType": @(activityType),
                                         @"tag": tag ?: [NSNull null],
                                         @"activityId": activityId ?: [NSNull null]}];
}

- (void)brandKinesisOnPushClickInfo:(NSDictionary *)payload {
    [self emit:EventPushClickInfo body:@{@"payload": payload ?: @{}}];
}

- (void)brandkinesisCampaignDetailsLoaded {
    [self emit:EventCampaignDetailsLoaded body:@{}];
}

#ifdef RCT_NEW_ARCH_ENABLED
- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params {
    return std::make_shared<facebook::react::NativeUpshotSpecJSI>(params);
}
#endif

@end
