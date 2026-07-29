package com.zeekgps.cordova.barcode;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class BarcodeScan extends CordovaPlugin {
    static final int CAMERA_REQUEST = 7401;
    static final int SCAN_REQUEST = 7402;
    private CallbackContext callback;
    private JSONObject options;

    @Override public boolean execute(String action, JSONArray args, CallbackContext cb) throws JSONException {
        if (!"scan".equals(action)) return false;
        callback = cb;
        options = args.optJSONObject(0) == null ? new JSONObject() : args.optJSONObject(0);
        if (cordova.hasPermission(Manifest.permission.CAMERA)) launch();
        else cordova.requestPermission(this, CAMERA_REQUEST, Manifest.permission.CAMERA);
        return true;
    }

    private void launch() {
        Intent intent = new Intent(cordova.getActivity(), BarcodeActivity.class);
        intent.putExtra(BarcodeActivity.EXTRA_OPTIONS, options.toString());
        cordova.startActivityForResult(this, intent, SCAN_REQUEST);
    }

    @Override public void onRequestPermissionResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode != CAMERA_REQUEST || callback == null) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) launch();
        else { callback.error("Camera permission denied"); callback = null; }
    }

    @Override public void onActivityResult(int requestCode, int resultCode, Intent intent) {
        if (requestCode != SCAN_REQUEST || callback == null) return;
        try {
            JSONObject result = new JSONObject();
            boolean cancelled = resultCode != Activity.RESULT_OK || intent == null;
            result.put("text", cancelled ? "" : intent.getStringExtra("text"));
            result.put("format", cancelled ? "" : intent.getStringExtra("format"));
            result.put("cancelled", cancelled);
            callback.sendPluginResult(new PluginResult(PluginResult.Status.OK, result));
        } catch (JSONException error) { callback.error(error.getMessage()); }
        callback = null;
    }
}
