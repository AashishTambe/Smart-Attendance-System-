<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Faculty Dashboard</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Faculty</span></div><nav><a href="<%=request.getContextPath()%>/reports">Reports</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container">
<h1>Faculty Dashboard</h1>
<section class="card"><h2>Start New Session</h2>
<form class="grid-form" method="post" action="<%=request.getContextPath()%>/sessions">
<input type="hidden" name="action" value="create">
<label>Session Name<input name="sessionName" required></label><label>Subject<input name="subjectName" required></label><label>Class<input name="className" required></label><label>Date<input type="date" name="sessionDate" value="<%=java.time.LocalDate.now()%>" required></label>
<button class="btn primary" type="submit">Create &amp; Open Scanner</button></form></section>
<section class="card"><h2>My Sessions</h2><table><thead><tr><th>Name</th><th>Subject</th><th>Class</th><th>Date</th><th>Status</th><th>Action</th></tr></thead><tbody>
<% for (AttendanceSession s : (List<AttendanceSession>) request.getAttribute("sessions")) { %>
<tr><td><%=s.getSessionName()%></td><td><%=s.getSubjectName()%></td><td><%=s.getClassName()%></td><td><%=s.getSessionDate()%></td><td><%=s.getStatus()%></td><td>
<% if ("OPEN".equals(s.getStatus())) { %><a class="btn small" href="<%=request.getContextPath()%>/sessions/scan/<%=s.getSessionId()%>">Resume</a>
<form class="inline" method="post" action="<%=request.getContextPath()%>/sessions"><input type="hidden" name="action" value="close"><input type="hidden" name="sessionId" value="<%=s.getSessionId()%>"><button class="btn small danger" type="submit">Close</button></form>
<% } else { %><span>Closed</span><% } %></td></tr><% } %>
</tbody></table></section></main></body></html>
