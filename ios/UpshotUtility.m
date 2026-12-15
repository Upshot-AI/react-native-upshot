//
//  UpshotUtility.m
//  UpshotReact
//
//  Created by Vinod K on 9/3/20.
//  Copyright © 2020 [x]cubeLabs. All rights reserved.
//

#import "UpshotUtility.h"

@implementation UpshotUtility {
    NSString *deviceToken;
    NSMutableArray<NSDictionary *> *pushPayloads;
}

+ (instancetype)sharedUtility {
    static dispatch_once_t onceToken;
    static UpshotUtility *sharedUtility = nil;
    dispatch_once(&onceToken, ^{
        sharedUtility = [[UpshotUtility alloc] init];
    });
    return sharedUtility;
}

- (instancetype)init {
    self = [super init];
    if (self) {
        pushPayloads = [NSMutableArray array];
    }
    return self;
}

- (void)applicationDidRegisterWithDeviceToken:(NSData *)token {
    deviceToken = [self hexStringFromData:token];
    if (deviceToken != nil && [self.delegate respondsToSelector:@selector(didReceivePushToken:)]) {
        [self.delegate didReceivePushToken:deviceToken];
    }
}

- (void)didReceivePushNotifcationWithResponse:(NSDictionary *)userInfo {
    if (userInfo == nil) {
        return;
    }
    if ([self.delegate respondsToSelector:@selector(didReceivePushPayload:)]) {
        [self.delegate didReceivePushPayload:userInfo];
    } else {
        @synchronized (pushPayloads) {
            [pushPayloads addObject:userInfo];
        }
    }
}

- (NSString *)getDeviceToken {
    return deviceToken;
}

- (NSArray<NSDictionary *> *)getPushPayloads {
    @synchronized (pushPayloads) {
        return [pushPayloads copy];
    }
}

- (void)removeAllObjects {
    @synchronized (pushPayloads) {
        [pushPayloads removeAllObjects];
    }
}

- (NSString *)hexStringFromData:(NSData *)data {
    NSUInteger dataLength = data.length;
    if (dataLength == 0) {
        return nil;
    }
    const unsigned char *dataBuffer = (const unsigned char *)data.bytes;
    NSMutableString *hexString = [NSMutableString stringWithCapacity:(dataLength * 2)];
    for (NSUInteger i = 0; i < dataLength; ++i) {
        [hexString appendFormat:@"%02x", dataBuffer[i]];
    }
    return [hexString copy];
}

+ (NSDictionary *)convertJsonStringToJson:(NSString *)jsonString {
    if (jsonString.length == 0) {
        return nil;
    }
    NSData *data = [jsonString dataUsingEncoding:NSUTF8StringEncoding];
    id json = [NSJSONSerialization JSONObjectWithData:data options:0 error:nil];
    return [json isKindOfClass:[NSDictionary class]] ? json : nil;
}

+ (NSString *)convertJsonObjToJsonString:(id)json {
    id safe = [self bridgeSafeValue:json];
    if (![NSJSONSerialization isValidJSONObject:safe]) {
        return @"";
    }
    NSData *data = [NSJSONSerialization dataWithJSONObject:safe options:0 error:nil];
    return data ? [[NSString alloc] initWithData:data encoding:NSUTF8StringEncoding] : @"";
}

+ (NSString *)getInfoTypeForKey:(NSString *)key {
    static NSSet *externalIdKeys;
    static NSSet *dobKeys;
    static NSSet *userInfoKeys;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        externalIdKeys = [NSSet setWithArray:@[@"appuID", @"facebookID", @"twitterID", @"foursquareID",
                                               @"linkedinID", @"googleplusID", @"enterpriseUID",
                                               @"advertisingID", @"instagramID", @"pinterest"]];
        dobKeys = [NSSet setWithArray:@[@"year", @"month", @"day"]];
        userInfoKeys = [NSSet setWithArray:@[@"lastName", @"middleName", @"firstName", @"language",
                                             @"occupation", @"qualification", @"maritalStatus", @"phone",
                                             @"localeCode", @"userName", @"email", @"age", @"gender"]];
    });
    if ([externalIdKeys containsObject:key]) {
        return @"BKExternalId";
    }
    if ([dobKeys containsObject:key]) {
        return @"BKDob";
    }
    if ([userInfoKeys containsObject:key]) {
        return @"UserInfo";
    }
    return @"Others";
}

+ (id)bridgeSafeValue:(id)value {
    if (value == nil || value == [NSNull null]) {
        return [NSNull null];
    }
    if ([value isKindOfClass:[NSString class]] || [value isKindOfClass:[NSNumber class]]) {
        return value;
    }
    if ([value isKindOfClass:[NSDictionary class]]) {
        NSMutableDictionary *result = [NSMutableDictionary dictionaryWithCapacity:[value count]];
        [(NSDictionary *)value enumerateKeysAndObjectsUsingBlock:^(id key, id obj, BOOL *stop) {
            result[[key description]] = [self bridgeSafeValue:obj];
        }];
        return result;
    }
    if ([value isKindOfClass:[NSArray class]] || [value isKindOfClass:[NSSet class]]) {
        NSMutableArray *result = [NSMutableArray arrayWithCapacity:[value count]];
        for (id item in value) {
            [result addObject:[self bridgeSafeValue:item]];
        }
        return result;
    }
    if ([value isKindOfClass:[NSDate class]]) {
        return @((long long)[(NSDate *)value timeIntervalSince1970]);
    }
    if ([value isKindOfClass:[NSURL class]]) {
        return [(NSURL *)value absoluteString];
    }
    if ([value isKindOfClass:[NSError class]]) {
        return [(NSError *)value localizedDescription] ?: @"";
    }
    return [value description] ?: @"";
}

@end
