const test = require('node:test');
const assert = require('node:assert/strict');
const Module = require('node:module');
const original = Module._load;
let invocation;
Module._load = (id, parent, main) => id === 'cordova/exec' ? (...args) => { invocation = args; } : original(id, parent, main);
const scanner = require('../www/barcodescanner');
Module._load = original;
test('exposes historical scan bridge and preserves all options', () => {
  const success=()=>{}, failure=()=>{};
  const options={showTorchButton:true,preferFrontCamera:true,showFlipCameraButton:true,prompt:'scan',disableAnimations:true,disableSuccessBeep:true,resultDisplayDuration:500,formats:['CODE_128','QR_CODE']};
  scanner.scan(success,failure,options);
  assert.deepEqual(invocation,[success,failure,'BarcodeScan','scan',[{...options,formats:'CODE_128,QR_CODE'}]]);
});
test('defaults to every contracted format',()=>assert.equal(scanner._normalizeOptions().formats,'QR_CODE,CODE_39,CODE_93,CODE_128'));
test('rejects missing callbacks synchronously',()=>assert.throws(()=>scanner.scan(null,()=>{}),/callbacks/));
