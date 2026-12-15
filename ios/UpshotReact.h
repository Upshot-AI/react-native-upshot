//
//  UpshotReact.h
//  UpshotReact
//
//  Created by Vinod on 07/01/20.
//  Copyright © 2020 [x]cubeLabs. All rights reserved.
//

#import <React/RCTEventEmitter.h>
#import <Upshot/Upshot.h>

#ifdef RCT_NEW_ARCH_ENABLED
#import <RNUpshotSpec/RNUpshotSpec.h>

@interface UpshotReact : RCTEventEmitter <NativeUpshotSpec, BrandKinesisDelegate>
#else
#import <React/RCTBridgeModule.h>

@interface UpshotReact : RCTEventEmitter <RCTBridgeModule, BrandKinesisDelegate>
#endif

@end
