#import <Cordova/CDVPlugin.h>
#import <AVFoundation/AVFoundation.h>

@interface BarcodeScan : CDVPlugin <AVCaptureMetadataOutputObjectsDelegate>
- (void)scan:(CDVInvokedUrlCommand *)command;
@end
