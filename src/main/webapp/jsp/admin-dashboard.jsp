<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<!doctype html>
<html lang="en"><head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Administrator Dashboard</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Administrator</span></div>
<nav><a href="<%=request.getContextPath()%>/admin/students">Students</a><a href="<%=request.getContextPath()%>/admin/users">Users</a><a href="<%=request.getContextPath()%>/reports">Reports</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container">
<h1>Administrator Dashboard</h1>
<section class="stats">
<article><span>Active Students</span><strong><%=request.getAttribute("activeStudents")%></strong></article>
<article><span>Active Faculty</span><strong><%=request.getAttribute("facultyCount")%></strong></article>
<article><span>Today's Sessions</span><strong><%=request.getAttribute("todaySessions")%></strong></article>
<article><span>Today's Attendance</span><strong><%=request.getAttribute("todayAttendance")%></strong></article>
</section>
<section class="card actions"><a class="btn primary" href="<%=request.getContextPath()%>/admin/students">Manage Students</a><a class="btn primary" href="<%=request.getContextPath()%>/admin/users">Manage Users</a><a class="btn" href="<%=request.getContextPath()%>/reports">View Reports</a></section>
<section class="card"><h2>All Sessions</h2>
<table><thead><tr><th>Name</th><th>Subject</th><th>Class</th><th>Date</th><th>Status</th><th></th></tr></thead><tbody>
<% for (AttendanceSession s : (List<AttendanceSession>) request.getAttribute("sessions")) { %>
<tr><td><%=s.getSessionName()%></td><td><%=s.getSubjectName()%></td><td><%=s.getClassName()%></td><td><%=s.getSessionDate()%></td><td><%=s.getStatus()%></td><td><% if ("OPEN".equals(s.getStatus())) { %><a class="btn small" href="<%=request.getContextPath()%>/sessions/scan/<%=s.getSessionId()%>">Scanner</a><% } %></td></tr>
<% } %>
</tbody></table></section>
</main></body></html>
