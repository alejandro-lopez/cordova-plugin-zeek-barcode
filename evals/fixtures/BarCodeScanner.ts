                    cordova.plugins.barcodeScanner.scan(
                        (result)=> {
                            if (target == undefined) {
                                target = "#newimei";
                            }
                            // Si estamos haciendo pruebas escanea el codigo QR de ZMA o SmartCar en App Packager para
                            // apoyar con registros de prueba.

                            setTimeout(()=>{
                                this.readingCode = false;
                                masterClose = masterBackup;
                                updateViews();
                                unlockOrientation();
                            },1000);
                            if(result.text.length >0){
                                if(result.text.length == 15){
                                    this.barCodeText = result.text;
                                    Dialog.ConfirmarMulti("Confirmar IMEI Capturado",`¿Es <b>${result.text}</b> el IMEI correcto para el dispositivo GPS?`,opciones,"BarCodeScanner.procesarCodigo()");
                                }else{
                                    Dialog.Confirmar("IMEI Inválido","El valor capturado no corresponde a un IMEI válido.","Volver a Intentar","Cancelar",`BarCodeScanner.barCode('${target}')`);
                                }
                            }
                        },
                        (error) => {
                            console.error("Camera Error",error);
                            Dialog.Alerta("Permiso Insuficiente","Lo sentimos, la aplicación no tiene permiso para utilizar la Cámara.");
                            setTimeout(()=>{
                                this.readingCode = false;
                                masterClose = masterBackup;
                                updateViews();
                                unlockOrientation();
                            },1000);
                        },
                        {
                            "showTorchButton": true,
                            "preferFrontCamera" : false, // iOS and Android
                            "showFlipCameraButton" : false, // iOS and Android
                            "prompt" : "Coloque el código de barras en la zona de escaneo", // supported on Android only
                            //"orientation" : "landscape", // Android only (portrait|landscape), default unset so it rotates with the device
                            "disableAnimations" : true, // iOS
                            "disableSuccessBeep": false, // iOS
                            "resultDisplayDuration": 500,
                            "formats":"CODE_128,CODE_93,CODE_39,QR_CODE"
                        }
