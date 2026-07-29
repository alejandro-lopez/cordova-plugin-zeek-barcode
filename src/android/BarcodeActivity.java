package com.zeekgps.cordova.barcode;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import org.json.JSONObject;
import java.nio.ByteBuffer;
import java.util.*;

public final class BarcodeActivity extends Activity {
    public static final String EXTRA_OPTIONS = "options";
    private final MultiFormatReader reader = new MultiFormatReader();
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader images;
    private HandlerThread cameraThread;
    private Handler handler;
    private TextureView preview;
    private JSONObject options;
    private String cameraId;
    private boolean torch;
    private boolean completed;

    static Collection<BarcodeFormat> formats(String csv) {
        EnumSet<BarcodeFormat> out = EnumSet.noneOf(BarcodeFormat.class);
        for (String name : csv.split(",")) try { out.add(BarcodeFormat.valueOf(name.trim())); } catch (IllegalArgumentException ignored) { }
        if (out.isEmpty()) out.addAll(Arrays.asList(BarcodeFormat.QR_CODE, BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.CODE_128));
        return out;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setStatusBarColor(android.graphics.Color.TRANSPARENT);
        window.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        try { options = new JSONObject(getIntent().getStringExtra(EXTRA_OPTIONS)); } catch (Exception e) { options = new JSONObject(); }
        reader.setHints(Collections.singletonMap(DecodeHintType.POSSIBLE_FORMATS, formats(options.optString("formats", ""))));
        buildUi();
        cameraThread = new HandlerThread("barcode-camera"); cameraThread.start(); handler = new Handler(cameraThread.getLooper());
        preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture s,int w,int h){ openCamera(); }
            public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture s,int w,int h){}
            public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture s){ return true; }
            public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture s){}
        });
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this); preview = new TextureView(this); root.addView(preview, new FrameLayout.LayoutParams(-1,-1));
        LinearLayout controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER); controls.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel = button("Cancel", v -> cancel()); controls.addView(cancel);
        if (options.optBoolean("showTorchButton")) controls.addView(button("Torch", v -> { torch=!torch; repeat(); }));
        if (options.optBoolean("showFlipCameraButton")) controls.addView(button("Flip", v -> { closeCamera(); openCameraWithOppositeLens(); }));
        TextView prompt = new TextView(this); prompt.setText(options.optString("prompt")); prompt.setTextColor(android.graphics.Color.WHITE); prompt.setGravity(Gravity.CENTER); prompt.setBackgroundColor(0x66000000);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1,-2,Gravity.TOP); pp.topMargin=72; root.addView(prompt,pp);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM); cp.bottomMargin=48; root.addView(controls,cp); setContentView(root);
    }
    private Button button(String text, View.OnClickListener listener){ Button b=new Button(this); b.setText(text); b.setOnClickListener(listener); return b; }
    private void openCamera(){ open(false); }
    private void openCameraWithOppositeLens(){ open(true); }
    @SuppressWarnings("MissingPermission") private void open(boolean flip) {
        try {
            CameraManager manager=(CameraManager)getSystemService(Context.CAMERA_SERVICE);
            int wanted=options.optBoolean("preferFrontCamera") ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK;
            if (flip) wanted = wanted==CameraCharacteristics.LENS_FACING_FRONT ? CameraCharacteristics.LENS_FACING_BACK : CameraCharacteristics.LENS_FACING_FRONT;
            cameraId=null; for(String id:manager.getCameraIdList()){ Integer facing=manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING); if(facing!=null&&facing==wanted){cameraId=id;break;} } if(cameraId==null) cameraId=manager.getCameraIdList()[0];
            manager.openCamera(cameraId,new CameraDevice.StateCallback(){ public void onOpened(CameraDevice c){camera=c;configure();} public void onDisconnected(CameraDevice c){c.close();} public void onError(CameraDevice c,int e){c.close();fail("Camera error "+e);} },handler);
        } catch(Exception e){ fail(e.getMessage()); }
    }
    private void configure(){ try {
        android.graphics.SurfaceTexture texture=preview.getSurfaceTexture(); texture.setDefaultBufferSize(1280,720); Surface surface=new Surface(texture);
        images=ImageReader.newInstance(1280,720,ImageFormat.YUV_420_888,2); images.setOnImageAvailableListener(this::decode,handler);
        camera.createCaptureSession(Arrays.asList(surface,images.getSurface()),new CameraCaptureSession.StateCallback(){public void onConfigured(CameraCaptureSession s){session=s;repeat();}public void onConfigureFailed(CameraCaptureSession s){fail("Camera configuration failed");}},handler);
    }catch(Exception e){fail(e.getMessage());}}
    private void repeat(){ if(camera==null||session==null)return; try{ CaptureRequest.Builder b=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW); b.addTarget(new Surface(preview.getSurfaceTexture()));b.addTarget(images.getSurface());b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);b.set(CaptureRequest.FLASH_MODE,torch?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);session.setRepeatingRequest(b.build(),null,handler);}catch(Exception e){fail(e.getMessage());}}
    private void decode(ImageReader source){ try(Image image=source.acquireLatestImage()){if(image==null||completed)return; Image.Plane p=image.getPlanes()[0];ByteBuffer buf=p.getBuffer();int width=image.getWidth(),height=image.getHeight(),rowStride=p.getRowStride(),pixelStride=p.getPixelStride();byte[] y=new byte[width*height];for(int row=0;row<height;row++){int base=row*rowStride;for(int col=0;col<width;col++)y[row*width+col]=buf.get(base+col*pixelStride);}PlanarYUVLuminanceSource lum=new PlanarYUVLuminanceSource(y,width,height,0,0,width,height,false);try{Result r=reader.decodeWithState(new BinaryBitmap(new HybridBinarizer(lum)));complete(r.getText(),r.getBarcodeFormat().name());}catch(NotFoundException ignored){}finally{reader.reset();}}}
    private void complete(String text,String format){if(completed)return;completed=true;runOnUiThread(()->{Intent data=new Intent().putExtra("text",text).putExtra("format",format);setResult(RESULT_OK,data);long delay=Math.max(0,options.optLong("resultDisplayDuration",0));preview.postDelayed(this::finish,delay);});}
    private void fail(String message){runOnUiThread(()->{setResult(RESULT_CANCELED,new Intent().putExtra("error",message));finish();});}
    private void cancel(){setResult(RESULT_CANCELED);finish();}
    @Override public void onBackPressed(){cancel();}
    private void closeCamera(){if(session!=null)session.close();if(camera!=null)camera.close();if(images!=null)images.close();session=null;camera=null;images=null;}
    @Override protected void onDestroy(){closeCamera();if(cameraThread!=null)cameraThread.quitSafely();super.onDestroy();}
}
