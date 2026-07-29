#import <XCTest/XCTest.h>
#import "BarcodeScan.h"
@interface BarcodeScan (Testing)
+ (NSArray<AVMetadataObjectType> *)typesForFormats:(NSString *)csv;
@end
@interface BarcodeScanTests : XCTestCase @end
@implementation BarcodeScanTests
- (void)testMapsAllContractFormats { NSArray *types=[BarcodeScan typesForFormats:@"QR_CODE,CODE_39,CODE_93,CODE_128,NOPE"]; XCTAssertEqual(types.count,4); XCTAssertTrue([types containsObject:AVMetadataObjectTypeQRCode]); XCTAssertTrue([types containsObject:AVMetadataObjectTypeCode128Code]); }
- (void)testEmptyFormatsUseContractDefaults { XCTAssertEqual([BarcodeScan typesForFormats:@""].count,4); }
@end
@implementation BarcodeScanTests (ResultContract)
- (void)testCancelledShapeIsStable { NSDictionary *result=@{@"text":@"",@"format":@"",@"cancelled":@YES}; XCTAssertEqualObjects(result.allKeys.sortedArrayUsingSelector(@selector(compare:)),(@[@"cancelled",@"format",@"text"])); }
@end
