// Exposes the plugin's push forwarding helper (UpshotUtility) to the Swift AppDelegate.
// Static libraries (the default) and `USE_FRAMEWORKS=static|dynamic` publish the header
// under different paths.
#if __has_include(<react_native_upshotsdk/UpshotUtility.h>)
#import <react_native_upshotsdk/UpshotUtility.h>
#else
#import <react-native-upshotsdk/UpshotUtility.h>
#endif
