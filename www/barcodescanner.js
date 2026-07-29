"use strict";
var exec = require("cordova/exec");
var OPTION_DEFAULTS = Object.freeze({showTorchButton:false,preferFrontCamera:false,showFlipCameraButton:false,prompt:"",disableAnimations:false,disableSuccessBeep:false,resultDisplayDuration:0,formats:"QR_CODE,CODE_39,CODE_93,CODE_128"});
function options(value) { var out = Object.assign({}, OPTION_DEFAULTS, value || {}); out.formats = Array.isArray(out.formats) ? out.formats.join(",") : out.formats; return out; }
exports.scan = function(success, failure, value) { if (typeof success !== "function" || typeof failure !== "function") throw new TypeError("scan requires success and failure callbacks"); exec(success, failure, "BarcodeScan", "scan", [options(value)]); };
exports._normalizeOptions = options;
