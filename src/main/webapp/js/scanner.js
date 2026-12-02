(function () {
    "use strict";

    var usbInput = document.getElementById("usbScan");
    var alertBox = document.getElementById("alertBox");
    var feedBody = document.getElementById("feedBody");
    var sessionId = document.getElementById("sessionId").value;
    var contextPath = document.getElementById("contextPath").value;
    var cameraToggle = document.getElementById("cameraToggle");
    var cameraStop = document.getElementById("cameraStop");
    var reader = null;
    var cameraRunning = false;
    var cameraBusy = false;
    var cameraCooldown = {};
    var markedRollNumbers = new Set();

    Array.prototype.forEach.call(feedBody.querySelectorAll("tr"), function (row) {
        var rollCell = row.cells[1];
        var rollNumber = rollCell ? rollCell.textContent.trim() : "";
        if (rollNumber) markedRollNumbers.add(rollNumber);
    });

    function refocusUsb() {
        window.setTimeout(function () { usbInput.focus(); }, 50);
    }

    usbInput.addEventListener("keydown", function (event) {
        if (event.key === "Enter") {
            event.preventDefault();
            var rollNumber = usbInput.value.trim();
            usbInput.value = "";
            if (rollNumber) processScan(rollNumber, "USB_SCANNER");
            refocusUsb();
        }
    });

    refocusUsb();

    function processScan(rollNumber, method) {
        rollNumber = String(rollNumber || "").trim();
        if (!rollNumber) return false;
        if (method === "WEBCAM") {
            var now = Date.now();
            if (cameraCooldown[rollNumber] && now - cameraCooldown[rollNumber] < 2500) return false;
            cameraCooldown[rollNumber] = now;
        }

        if (markedRollNumbers.has(rollNumber)) {
            showAlert("warning", "Already marked present in this session");
            return false;
        }

        submitScan(rollNumber, method);
        return true;
    }

    async function submitScan(rollNumber, method) {
        try {
            var body = new URLSearchParams();
            body.set("session_id", sessionId);
            body.set("roll_number", rollNumber.trim());
            body.set("scan_method", method);
            var response = await fetch(contextPath + "/attendance/scan", {
                method: "POST",
                headers: {"Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"},
                body: body
            });
            var data = await response.json();
            if (data.status === "DUPLICATE") {
                markedRollNumbers.add(rollNumber);
                showAlert("warning", data.message || "Already marked present in this session");
            } else if (data.status === "SUCCESS" && !markedRollNumbers.has(rollNumber)) {
                markedRollNumbers.add(rollNumber);
                showAlert("SUCCESS", data.message);
                addFeed(data, method);
            } else if (data.status === "SUCCESS") {
                showAlert("warning", "Already marked present in this session");
            } else {
                showAlert("ERROR", data.message);
            }
        } catch (error) {
            console.error("Attendance scan submission failed:", error);
            showAlert("ERROR", "Unable to contact attendance service");
        }
    }

    function showAlert(status, message) {
        alertBox.hidden = false;
        alertBox.className = "alert" + (status === "SUCCESS" ? " alert-success" :
            status === "warning" || status === "DUPLICATE" ? " alert-warning" : " alert-error");
        alertBox.textContent = message;
    }

    function clearAlert() {
        alertBox.hidden = true;
        alertBox.className = "alert";
        alertBox.textContent = "";
    }

    function addFeed(data, method) {
        if (!data.student) return;
        var row = document.createElement("tr");
        row.className = "feed-success";
        var cells = [
            data.timestamp,
            data.student.rollNumber,
            data.student.fullName,
            method
        ];
        cells.forEach(function (text) {
            var cell = document.createElement("td");
            cell.textContent = text;
            row.appendChild(cell);
        });
        feedBody.insertBefore(row, feedBody.firstChild);
    }

    function cameraFormats() {
        return [
            Html5QrcodeSupportedFormats.CODE_128,
            Html5QrcodeSupportedFormats.CODE_39,
            Html5QrcodeSupportedFormats.CODE_93,
            Html5QrcodeSupportedFormats.EAN_13,
            Html5QrcodeSupportedFormats.EAN_8,
            Html5QrcodeSupportedFormats.UPC_A,
            Html5QrcodeSupportedFormats.UPC_E,
            Html5QrcodeSupportedFormats.ITF,
            Html5QrcodeSupportedFormats.CODABAR
        ];
    }

    function createReader() {
        return new Html5Qrcode("reader", {
            formatsToSupport: cameraFormats(),
            experimentalFeatures: {useBarCodeDetectorIfSupported: true}
        });
    }

    async function cameraTargets() {
        var targets = [];
        try {
            var cameras = await Html5Qrcode.getCameras();
            if (cameras.length) {
                var preferredCamera = cameras.find(function (camera) {
                    return /back|rear|environment/i.test(camera.label || "");
                });
                targets.push(preferredCamera ? preferredCamera.id : cameras[0].id);
            }
        } catch (error) {
            console.warn("Unable to enumerate cameras; trying default facing modes.", error);
        }
        targets.push({facingMode: "environment"}, {facingMode: "user"});
        return targets;
    }

    function cameraConfig(includeContinuousFocus) {
        var videoConstraints = {
            width: {min: 640, ideal: 1280},
            height: {min: 480, ideal: 720}
        };
        if (includeContinuousFocus) {
            videoConstraints.advanced = [{focusMode: "continuous"}];
        }
        return {
            fps: 15,
            qrbox: function (viewfinderWidth, viewfinderHeight) {
                return {
                    width: Math.floor(viewfinderWidth * 0.90),
                    height: Math.floor(viewfinderHeight * 0.45)
                };
            },
            disableFlip: false,
            videoConstraints: videoConstraints
        };
    }

    function isFocusConstraintError(error) {
        var message = error && error.message ? error.message : String(error);
        return (error && error.constraint === "focusMode") || /focusMode/i.test(message);
    }

    function formatName(decodedResult) {
        var format = decodedResult && decodedResult.result && decodedResult.result.format;
        return format && format.formatName ? format.formatName : "Unknown";
    }

    function playConfirmationBeep() {
        var AudioContextType = window.AudioContext || window.webkitAudioContext;
        if (!AudioContextType) return;

        try {
            var audioContext = new AudioContextType();
            audioContext.resume().then(function () {
                var oscillator = audioContext.createOscillator();
                var gain = audioContext.createGain();
                oscillator.frequency.value = 880;
                oscillator.type = "sine";
                gain.gain.setValueAtTime(0.0001, audioContext.currentTime);
                gain.gain.exponentialRampToValueAtTime(0.15, audioContext.currentTime + 0.01);
                gain.gain.exponentialRampToValueAtTime(0.0001, audioContext.currentTime + 0.12);
                oscillator.connect(gain);
                gain.connect(audioContext.destination);
                oscillator.start();
                oscillator.stop(audioContext.currentTime + 0.13);
                oscillator.onended = function () { audioContext.close(); };
            }).catch(function (error) {
                console.warn("Unable to resume barcode confirmation audio:", error);
                audioContext.close();
            });
        } catch (error) {
            console.warn("Unable to play barcode confirmation beep:", error);
        }
    }

    function onBarcodeDecoded(decodedText, decodedResult) {
        var barcode = String(decodedText || "").trim();
        var format = formatName(decodedResult);
        console.log("Webcam decoded barcode:", decodedText, "Format:", format);
        if (processScan(barcode, "WEBCAM")) {
            playConfirmationBeep();
        }
    }

    function setCameraBusy(busy) {
        cameraBusy = busy;
        cameraToggle.disabled = busy;
        cameraStop.disabled = busy;
    }

    async function startWithCamera(cameraTarget) {
        reader = createReader();
        try {
            await reader.start(cameraTarget, cameraConfig(true), onBarcodeDecoded, function () {});
        } catch (error) {
            if (!isFocusConstraintError(error)) throw error;
            console.warn("Continuous focus is unsupported; retrying with default focus.", error);
            await reader.clear();
            reader = createReader();
            await reader.start(cameraTarget, cameraConfig(false), onBarcodeDecoded, function () {});
        }
        cameraRunning = true;
    }

    async function startCamera() {
        if (typeof Html5Qrcode === "undefined") {
            showAlert("ERROR", "Camera scanner library could not be loaded");
            return;
        }

        if (cameraBusy || cameraRunning) return;
        setCameraBusy(true);
        try {
            var targets = await cameraTargets();
            var lastError = null;
            for (var index = 0; index < targets.length; index++) {
                try {
                    if (reader) {
                        await reader.clear();
                        reader = null;
                    }
                    await startWithCamera(targets[index]);
                    break;
                } catch (error) {
                    lastError = error;
                    console.warn("Unable to start camera with requested source:", error);
                    if (reader) {
                        await reader.clear();
                        reader = null;
                    }
                }
            }
            if (!cameraRunning) {
                throw lastError || new Error("No camera could be started");
            }
            cameraToggle.hidden = true;
            cameraStop.hidden = false;
            clearAlert();
            refocusUsb();
        } catch (error) {
            console.error("Unable to start camera scanner:", error);
            showAlert("ERROR", "Unable to start camera. Check camera permission.");
            if (reader) {
                try {
                    await reader.clear();
                    reader = null;
                } catch (clearError) {
                    console.error("Unable to clear failed camera scanner:", clearError);
                }
            }
        } finally {
            setCameraBusy(false);
        }
    }

    async function stopCamera() {
        if (cameraBusy) return false;
        setCameraBusy(true);
        var stopped = false;
        try {
            if (reader && cameraRunning) await reader.stop();
            cameraRunning = false;
            if (reader) {
                await reader.clear();
                reader = null;
            }
            stopped = true;
        } catch (error) {
            console.error("Unable to stop camera scanner:", error);
            showAlert("ERROR", "Unable to stop camera cleanly. Please try again.");
        } finally {
            cameraToggle.hidden = cameraRunning;
            cameraStop.hidden = !cameraRunning;
            setCameraBusy(false);
        }
        if (stopped) refocusUsb();
        return stopped;
    }

    cameraToggle.addEventListener("click", function () { startCamera(); });
    cameraStop.addEventListener("click", function () { stopCamera(); });
})();
