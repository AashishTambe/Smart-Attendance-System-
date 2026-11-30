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
    var cameraCooldown = {};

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

    document.addEventListener("click", function () { if (!cameraRunning) refocusUsb(); });
    refocusUsb();

    async function processScan(rollNumber, method) {
        var now = Date.now();
        if (method === "WEBCAM") {
            if (cameraCooldown[rollNumber] && now - cameraCooldown[rollNumber] < 2500) return;
            cameraCooldown[rollNumber] = now;
        }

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
            var result = await response.json();
            showAlert(result.status, result.message);
            if (result.status === "success" || result.status === "warning") addFeed(result);
        } catch (error) {
            showAlert("error", "Unable to contact attendance service");
        }
    }

    function showAlert(status, message) {
        alertBox.hidden = false;
        alertBox.className = "alert " + (status === "success" ? "alert-success" :
            status === "warning" ? "alert-warning" : "alert-error");
        alertBox.textContent = message;
    }

    function addFeed(result) {
        if (!result.student) return;
        var row = document.createElement("tr");
        row.className = result.status === "success" ? "feed-success" : "feed-warning";
        var cells = [
            result.timestamp,
            result.student.rollNumber,
            result.student.fullName,
            cameraRunning ? "WEBCAM" : "USB_SCANNER"
        ];
        cells.forEach(function (text) {
            var cell = document.createElement("td");
            cell.textContent = text;
            row.appendChild(cell);
        });
        feedBody.insertBefore(row, feedBody.firstChild);
    }

    function cameraFormats() {
        if (typeof Html5QrcodeSupportedFormats === "undefined") return undefined;
        return [
            Html5QrcodeSupportedFormats.CODE_128,
            Html5QrcodeSupportedFormats.CODE_39,
            Html5QrcodeSupportedFormats.EAN_13,
            Html5QrcodeSupportedFormats.CODE_93,
            Html5QrcodeSupportedFormats.ITF
        ];
    }

    async function startCamera() {
        if (typeof Html5Qrcode === "undefined") {
            showAlert("error", "Camera scanner library could not be loaded");
            return;
        }
        reader = reader || new Html5Qrcode("reader");
        var formats = cameraFormats();
        var config = formats ? {formatsToSupport: formats} : undefined;
        try {
            await reader.start({facingMode: "environment"},
                {fps: 10, qrbox: {width: 280, height: 120}, formatsToSupport: config ? config.formatsToSupport : undefined},
                function (decodedText) { processScan(decodedText, "WEBCAM"); },
                function () {});
            cameraRunning = true;
            cameraToggle.hidden = true;
            cameraStop.hidden = false;
        } catch (error) {
            showAlert("error", "Unable to start camera. Check camera permission.");
        }
    }

    async function stopCamera() {
        if (reader && cameraRunning) {
            await reader.stop();
            cameraRunning = false;
        }
        cameraToggle.hidden = false;
        cameraStop.hidden = true;
        refocusUsb();
    }

    cameraToggle.addEventListener("click", startCamera);
    cameraStop.addEventListener("click", stopCamera);
})();
