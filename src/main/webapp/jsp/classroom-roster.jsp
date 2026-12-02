<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<% Classroom classroom = (Classroom) request.getAttribute("classroom"); %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Classroom Roster</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Classroom Roster</span></div>
<nav><a href="<%=request.getContextPath()%>/faculty/dashboard">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1><%=h(classroom.getClassroomName())%></h1>
<p><%=h(classroom.getSubjectName())%> &middot; <%=h(classroom.getClassName())%> &middot; Join code <strong><%=h(classroom.getJoinCode())%></strong></p>
<section class="card"><h2>Enrolled students</h2><table><thead><tr><th>Roll Number</th><th>Name</th><th>Enrolled</th></tr></thead><tbody>
<% for (ClassroomEnrollment enrollment : (List<ClassroomEnrollment>) request.getAttribute("roster")) { %>
<tr><td><%=h(enrollment.getRollNumber())%></td><td><%=h(enrollment.getStudentName())%></td><td><%=enrollment.getJoinedAt()%></td></tr>
<% } %></tbody></table></section></main></body></html>
