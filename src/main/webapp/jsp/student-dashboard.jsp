<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<% AttendanceSummary overall = (AttendanceSummary) request.getAttribute("overall"); %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Student Dashboard</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Student Portal</span></div><nav><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container">
<h1>Welcome, <%=h(((Student) request.getAttribute("student")).getFullName())%></h1>
<% if (session.getAttribute("flashError") != null) { %><div class="alert alert-error"><%=h(session.getAttribute("flashError"))%></div><% session.removeAttribute("flashError"); } %>
<% if (session.getAttribute("flashSuccess") != null) { %><div class="alert alert-success"><%=h(session.getAttribute("flashSuccess"))%></div><% session.removeAttribute("flashSuccess"); } %>
<section class="stats student-stats">
<article><span>Overall Attendance</span><strong><%=overall.getAttendancePercentage()%>%</strong></article>
<article><span>Classes Attended / Held</span><strong><%=overall.getAttendedSessions()%> / <%=overall.getTotalSessions()%></strong></article>
<article><span>Enrolled Classrooms</span><strong><%=overall.getEnrolledClassrooms()%></strong></article>
</section>
<section class="card"><h2>Join a Classroom</h2>
<form class="join-class-form" method="post" action="<%=request.getContextPath()%>/student/dashboard">
<label>Classroom join code<input name="joinCode" maxlength="8" pattern="[A-Za-z0-9]{6,8}" required></label>
<button class="btn primary" type="submit">Join Classroom</button></form></section>
<section><h2>My Classrooms</h2><div class="classroom-grid">
<% for (AttendanceSummary c : (List<AttendanceSummary>) request.getAttribute("classrooms")) {
    String color = c.getAttendancePercentage() >= 75 ? "good" : c.getAttendancePercentage() >= 60 ? "warning" : "poor"; %>
<article class="card student-classroom">
<h3><%=h(c.getClassroomName())%></h3><p><%=h(c.getSubjectName())%></p>
<div class="attendance-label <%=color%>"><strong><%=c.getAttendancePercentage()%>%</strong>
<span><%=c.getAttendedSessions()%> / <%=c.getTotalSessions()%> sessions</span></div>
<div class="progress-track"><div class="progress-fill <%=color%>" style="width:<%=c.getAttendancePercentage()%>%"></div></div>
</article>
<% } %></div></section>
<section class="card"><h2>My Attendance History</h2>
<form class="grid-form history-filters" method="get" action="<%=request.getContextPath()%>/student/dashboard">
<label>Classroom<select name="classroomId"><option value="">All classrooms</option>
<% String selectedClassroom = request.getParameter("classroomId");
   for (AttendanceSummary c : (List<AttendanceSummary>) request.getAttribute("classrooms")) { %>
<option value="<%=c.getClassroomId()%>" <%=String.valueOf(c.getClassroomId()).equals(selectedClassroom)?"selected":""%>><%=h(c.getClassroomName())%> &mdash; <%=h(c.getSubjectName())%></option>
<% } %></select></label>
<label>Month<select name="month"><option value="">All months</option>
<% for (int month = 1; month <= 12; month++) { %><option value="<%=month%>" <%=String.valueOf(month).equals(request.getParameter("month"))?"selected":""%>><%=java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)%></option><% } %>
</select></label><button class="btn primary" type="submit">Filter History</button></form>
<table><thead><tr><th>Date</th><th>Time</th><th>Classroom / Subject</th><th>Session</th><th>Status</th></tr></thead><tbody>
<% for (AttendanceSummary row : (List<AttendanceSummary>) request.getAttribute("history")) { %>
<tr><td><%=row.getSessionDate()%></td><td><%=row.getSessionTime()==null?"&mdash;":row.getSessionTime()%></td>
<td><%=h(row.getClassroomName())%> / <%=h(row.getSubjectName())%></td><td><%=h(row.getSessionName())%></td>
<td><span class="attendance-label <%= "PRESENT".equals(row.getStatus())?"good":"poor" %>"><%=h(row.getStatus())%></span></td></tr>
<% } %></tbody></table>
</section></main></body></html>
