#!/usr/bin/env node
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const live=path.resolve(__dirname,'../../typescript/BarCodeScanner.ts');
const appPath=process.argv[2] || (fs.existsSync(live) ? live : path.resolve(__dirname,'fixtures/BarCodeScanner.ts'));
const app=fs.readFileSync(appPath,'utf8');
const bridge=fs.readFileSync(path.resolve(__dirname,'../www/barcodescanner.js'),'utf8');
assert.match(app,/cordova\.plugins\.barcodeScanner\.scan\s*\(/);
const call=app.match(/cordova\.plugins\.barcodeScanner\.scan\([\s\S]*?"formats"\s*:\s*"([^"]+)"[\s\S]*?\n\s*}\s*\n\s*\);/);assert.ok(call,'cannot locate scanner call and options');
const options=['showTorchButton','preferFrontCamera','showFlipCameraButton','prompt','disableAnimations','disableSuccessBeep','resultDisplayDuration','formats'];for(const key of options){assert.match(call[0],new RegExp(key));assert.match(bridge,new RegExp(key));}
for(const format of call[1].split(','))assert.match(bridge,new RegExp(format));
console.log(`PASS public contract: ${options.length} options, ${call[1].split(',').length} formats`);
