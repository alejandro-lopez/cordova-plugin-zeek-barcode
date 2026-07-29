#import "BarcodeScan.h"
#import <AudioToolbox/AudioToolbox.h>

@interface BarcodeScan ()
@property AVCaptureSession *session;
@property AVCaptureVideoPreviewLayer *preview;
@property UIViewController *scanner;
@property NSString *callbackId;
@property NSDictionary *options;
@property UIButton *torchButton;
@end

@implementation BarcodeScan

+ (NSArray<AVMetadataObjectType> *)typesForFormats:(NSString *)csv {
    NSDictionary *map = @{ @"QR_CODE": AVMetadataObjectTypeQRCode, @"CODE_39": AVMetadataObjectTypeCode39Code,
        @"CODE_93": AVMetadataObjectTypeCode93Code, @"CODE_128": AVMetadataObjectTypeCode128Code };
    NSMutableArray *types = [NSMutableArray array];
    for (NSString *name in [csv componentsSeparatedByString:@","]) { NSString *type = map[[name stringByTrimmingCharactersInSet:NSCharacterSet.whitespaceCharacterSet]]; if (type) [types addObject:type]; }
    return types.count ? types : map.allValues;
}

- (void)scan:(CDVInvokedUrlCommand *)command {
    self.callbackId = command.callbackId;
    self.options = command.arguments.firstObject ?: @{};
    dispatch_async(dispatch_get_main_queue(), ^{
        AVAuthorizationStatus status = [AVCaptureDevice authorizationStatusForMediaType:AVMediaTypeVideo];
        if (status == AVAuthorizationStatusAuthorized) [self presentScanner];
        else if (status == AVAuthorizationStatusNotDetermined) [AVCaptureDevice requestAccessForMediaType:AVMediaTypeVideo completionHandler:^(BOOL granted) { dispatch_async(dispatch_get_main_queue(), ^{ granted ? [self presentScanner] : [self fail:@"Camera permission denied"]; }); }];
        else [self fail:@"Camera permission denied"];
    });
}

- (AVCaptureDevice *)camera {
    AVCaptureDevicePosition wanted = [self.options[@"preferFrontCamera"] boolValue] ? AVCaptureDevicePositionFront : AVCaptureDevicePositionBack;
    AVCaptureDeviceDiscoverySession *discovery = [AVCaptureDeviceDiscoverySession discoverySessionWithDeviceTypes:@[AVCaptureDeviceTypeBuiltInWideAngleCamera] mediaType:AVMediaTypeVideo position:wanted];
    return discovery.devices.firstObject;
}

- (void)presentScanner {
    self.scanner = [UIViewController new]; self.scanner.view.backgroundColor = UIColor.blackColor;
    self.session = [AVCaptureSession new]; NSError *error; AVCaptureDeviceInput *input = [AVCaptureDeviceInput deviceInputWithDevice:self.camera error:&error];
    if (!input || ![self.session canAddInput:input]) { [self fail:error.localizedDescription ?: @"Camera unavailable"]; return; }
    [self.session addInput:input]; AVCaptureMetadataOutput *output = [AVCaptureMetadataOutput new];
    if (![self.session canAddOutput:output]) { [self fail:@"Scanner output unavailable"]; return; }
    [self.session addOutput:output]; [output setMetadataObjectsDelegate:self queue:dispatch_get_main_queue()]; output.metadataObjectTypes = [BarcodeScan typesForFormats:self.options[@"formats"] ?: @""];
    self.preview = [AVCaptureVideoPreviewLayer layerWithSession:self.session]; self.preview.videoGravity = AVLayerVideoGravityResizeAspectFill; self.preview.frame = self.scanner.view.bounds; [self.scanner.view.layer addSublayer:self.preview];
    UILabel *prompt = [[UILabel alloc] initWithFrame:CGRectMake(20, 60, UIScreen.mainScreen.bounds.size.width - 40, 70)]; prompt.text=self.options[@"prompt"];prompt.textColor=UIColor.whiteColor;prompt.textAlignment=NSTextAlignmentCenter;prompt.numberOfLines=2;[self.scanner.view addSubview:prompt];
    UIButton *cancel=[self button:@"Cancel" action:@selector(cancel)]; cancel.frame=CGRectMake(20,UIScreen.mainScreen.bounds.size.height-90,90,50);[self.scanner.view addSubview:cancel];
    if ([self.options[@"showTorchButton"] boolValue]) { self.torchButton=[self button:@"Torch" action:@selector(toggleTorch)];self.torchButton.frame=CGRectMake(125,UIScreen.mainScreen.bounds.size.height-90,90,50);[self.scanner.view addSubview:self.torchButton]; }
    if ([self.options[@"showFlipCameraButton"] boolValue]) { UIButton *flip=[self button:@"Flip" action:@selector(flipCamera)];flip.frame=CGRectMake(230,UIScreen.mainScreen.bounds.size.height-90,90,50);[self.scanner.view addSubview:flip]; }
    [self.viewController presentViewController:self.scanner animated:![self.options[@"disableAnimations"] boolValue] completion:^{ dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED,0), ^{ [self.session startRunning]; }); }];
}
- (UIButton *)button:(NSString *)title action:(SEL)action { UIButton *b=[UIButton buttonWithType:UIButtonTypeSystem];[b setTitle:title forState:UIControlStateNormal];b.backgroundColor=UIColor.whiteColor;[b addTarget:self action:action forControlEvents:UIControlEventTouchUpInside];return b; }
- (void)metadataOutput:(AVCaptureMetadataOutput *)output didOutputMetadataObjects:(NSArray *)objects fromConnection:(AVCaptureConnection *)connection { AVMetadataMachineReadableCodeObject *code=objects.firstObject;if (!code.stringValue)return;[self.session stopRunning];if (![self.options[@"disableSuccessBeep"] boolValue]) AudioServicesPlaySystemSound(1057); NSTimeInterval delay=MAX(0,[self.options[@"resultDisplayDuration"] doubleValue]/1000.0);dispatch_after(dispatch_time(DISPATCH_TIME_NOW,(int64_t)(delay*NSEC_PER_SEC)),dispatch_get_main_queue(),^{[self finish:@{@"text":code.stringValue,@"format":[self contractFormat:code.type],@"cancelled":@NO}];}); }
- (NSString *)contractFormat:(AVMetadataObjectType)type { NSDictionary *map=@{AVMetadataObjectTypeQRCode:@"QR_CODE",AVMetadataObjectTypeCode39Code:@"CODE_39",AVMetadataObjectTypeCode93Code:@"CODE_93",AVMetadataObjectTypeCode128Code:@"CODE_128"};return map[type]?:type; }
- (void)toggleTorch { AVCaptureDevice *d=self.camera;if(!d.hasTorch)return;NSError *e;if([d lockForConfiguration:&e]){d.torchMode=d.torchMode==AVCaptureTorchModeOn?AVCaptureTorchModeOff:AVCaptureTorchModeOn;[d unlockForConfiguration];} }
- (void)flipCamera { BOOL front=[self.options[@"preferFrontCamera"] boolValue];NSMutableDictionary *o=[self.options mutableCopy];o[@"preferFrontCamera"]=@(!front);self.options=o;[self.session stopRunning];for(AVCaptureInput *i in self.session.inputs)[self.session removeInput:i];NSError *e;AVCaptureDeviceInput *input=[AVCaptureDeviceInput deviceInputWithDevice:self.camera error:&e];if(input&&[self.session canAddInput:input])[self.session addInput:input];[self.session startRunning]; }
- (void)cancel { [self finish:@{@"text":@"",@"format":@"",@"cancelled":@YES}]; }
- (void)fail:(NSString *)message { CDVPluginResult *r=[CDVPluginResult resultWithStatus:CDVCommandStatus_ERROR messageAsString:message];[self.commandDelegate sendPluginResult:r callbackId:self.callbackId];self.callbackId=nil; }
- (void)finish:(NSDictionary *)payload { dispatch_async(dispatch_get_main_queue(), ^{ [self.session stopRunning]; [self.scanner dismissViewControllerAnimated:![self.options[@"disableAnimations"] boolValue] completion:nil];CDVPluginResult *r=[CDVPluginResult resultWithStatus:CDVCommandStatus_OK messageAsDictionary:payload];[self.commandDelegate sendPluginResult:r callbackId:self.callbackId];self.callbackId=nil;self.session=nil;self.scanner=nil; }); }
@end
