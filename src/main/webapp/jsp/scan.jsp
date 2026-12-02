<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<% AttendanceSession current = (AttendanceSession)request.getAttribute("session"); %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Barcode Attendance</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong><%=current.getSessionName()%></strong><span><%=current.getSubjectName()%> - <%=current.getClassName()%></span></div><nav><a href="<%=request.getContextPath()%>/<%= "ADMIN".equals(session.getAttribute("role"))?"admin/dashboard":"faculty/dashboard" %>">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container scan-layout">
<section class="card scanner-panel">
<h1>Scan Student Barcode</h1>
<div id="alertBox" class="alert" hidden></div>
<label for="usbScan">USB Scanner Input</label>
<input id="usbScan" class="scan-input" autocomplete="off" inputmode="text" placeholder="Scan roll number..." autofocus>
<div class="scan-actions"><button id="cameraToggle" class="btn primary" type="button">Start Camera</button><button id="cameraStop" class="btn" type="button" hidden>Stop Camera</button></div>
<div id="reader" class="qr-reader"></div>
</section>
<section class="card feed"><h2>Live Attendance Feed</h2><table><thead><tr><th>Time</th><th>Roll Number</th><th>Student</th><th>Method</th></tr></thead><tbody id="feedBody">
<% for (AttendanceRecord r : (List<AttendanceRecord>)request.getAttribute("records")) { %><tr><td><%=r.getAttendanceTime()%></td><td><%=r.getRollNumber()%></td><td><%=r.getStudentName()%></td><td><%=r.getScanMethod()%></td></tr><% } %>
</tbody></table></section>
</main>
<input type="hidden" id="sessionId" value="<%=current.getSessionId()%>">
<input type="hidden" id="contextPath" value="<%=request.getContextPath()%>">
<script src="https://unpkg.com/html5-qrcode@latest/html5-qrcode.min.js"></script>
<script src="<%=request.getContextPath()%>/js/scanner.js"></script></body></html>
