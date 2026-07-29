package com.zeekgps.cordova.barcode;
import static org.junit.Assert.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import java.util.*;
import org.junit.Test;
public class BarcodeActivityTest {
 @Test public void mapsContractFormatsAndIgnoresUnknownValues(){assertArrayEquals(new BarcodeFormat[]{BarcodeFormat.QR_CODE,BarcodeFormat.CODE_39,BarcodeFormat.CODE_93,BarcodeFormat.CODE_128},BarcodeActivity.formats("QR_CODE,CODE_39,CODE_93,CODE_128,NOPE").toArray());}
 @Test public void emptyFormatListUsesContractDefaults(){assertEquals(4,BarcodeActivity.formats("").size());}
 @Test public void readsQrAndEveryLinearContractFormat() throws Exception {
  for (BarcodeFormat format : new BarcodeFormat[]{BarcodeFormat.QR_CODE,BarcodeFormat.CODE_39,BarcodeFormat.CODE_93,BarcodeFormat.CODE_128}) {
   String value = format == BarcodeFormat.QR_CODE ? "ZEEK-QR-123" : "ZEEK123";
   BitMatrix matrix = new MultiFormatWriter().encode(value, format, 320, 160);
   byte[] pixels = new byte[matrix.getWidth()*matrix.getHeight()];
   for(int y=0;y<matrix.getHeight();y++) for(int x=0;x<matrix.getWidth();x++) pixels[y*matrix.getWidth()+x]=(byte)(matrix.get(x,y)?0:255);
   Result decoded = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(pixels,matrix.getWidth(),matrix.getHeight(),0,0,matrix.getWidth(),matrix.getHeight(),false))));
   assertEquals(value,decoded.getText()); assertEquals(format,decoded.getBarcodeFormat());
  }
 }
}
