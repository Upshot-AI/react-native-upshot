//
//  UpshotUtility.h
//  UpshotReact
//
//  Created by Vinod K on 9/3/20.
//  Copyright © 2020 [x]cubeLabs. All rights reserved.
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

@protocol UpshotUtilityDelegate <NSObject>

- (void)didReceivePushPayload:(NSDictionary *)userInfo;
- (void)didReceivePushToken:(NSString *)token;

@end

@interface UpshotUtility : NSObject

@property (nonatomic, weak, nullable) id<UpshotUtilityDelegate> delegate;

+ (instancetype)sharedUtility NS_SWIFT_NAME(shared());

/// Call from `application:didRegisterForRemoteNotificationsWithDeviceToken:`.
- (void)applicationDidRegisterWithDeviceToken:(NSData *)deviceToken
    NS_SWIFT_NAME(applicationDidRegister(deviceToken:));

/// Call when the user taps a notification (`userNotificationCenter:didReceiveNotificationResponse:`).
- (void)didReceivePushNotifcationWithResponse:(NSDictionary *)userInfo
    NS_SWIFT_NAME(didReceivePushNotification(userInfo:));

- (nullable NSString *)getDeviceToken;

/// Push payloads received before the React Native module was created.
- (NSArray<NSDictionary *> *)getPushPayloads;

- (void)removeAllObjects;

+ (nullable NSDictionary *)convertJsonStringToJson:(nullable NSString *)jsonString;

+ (NSString *)convertJsonObjToJsonString:(nullable id)json;

/// Returns `BKDob`, `BKExternalId`, `UserInfo` or `Others` for a profile key.
+ (NSString *)getInfoTypeForKey:(NSString *)key;

/// Recursively converts a value into types the React Native bridge can send
/// (NSDictionary, NSArray, NSString, NSNumber, NSNull). NSDate becomes epoch seconds.
+ (id)bridgeSafeValue:(nullable id)value;

@end

NS_ASSUME_NONNULL_END
