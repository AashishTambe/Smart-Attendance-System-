<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Attendance Reports</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong></div><nav><a href="<%=request.getContextPath()%>/<%= "ADMIN".equals(session.getAttribute("role"))?"admin/dashboard":"faculty/dashboard" %>">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1>Attendance Reports</h1>
<section class="card"><form class="grid-form" method="get" action="<%=request.getContextPath()%>/reports">
<label>Roll / Student<input name="roll" value="<%=request.getParameter("roll")==null?"":request.getParameter("roll")%>"></label>
<label>Start Date<input type="date" name="startDate" value="<%=request.getParameter("startDate")==null?"":request.getParameter("startDate")%>"></label>
<label>End Date<input type="date" name="endDate" value="<%=request.getParameter("endDate")==null?"":request.getParameter("endDate")%>"></label>
<label>Class<input name="className" value="<%=request.getParameter("className")==null?"":request.getParameter("className")%>"></label>
<label>Session<select name="sessionId"><option value="">All sessions</option><% for (AttendanceSession s : (List<AttendanceSession>)request.getAttribute("sessions")) { %><option value="<%=s.getSessionId()%>" <%=String.valueOf(s.getSessionId()).equals(request.getParameter("sessionId"))?"selected":""%>><%=s.getSessionName()%></option><% } %></select></label>
<button class="btn primary" type="submit">Filter</button></form></section>
<section class="card"><div class="toolbar"><strong>Total Present: <%=request.getAttribute("totalPresent")%></strong>
<form method="post" action="<%=request.getContextPath()%>/reports"><input type="hidden" name="roll" value="<%=request.getParameter("roll")==null?"":request.getParameter("roll")%>"><input type="hidden" name="startDate" value="<%=request.getParameter("startDate")==null?"":request.getParameter("startDate")%>"><input type="hidden" name="endDate" value="<%=request.getParameter("endDate")==null?"":request.getParameter("endDate")%>"><input type="hidden" name="className" value="<%=request.getParameter("className")==null?"":request.getParameter("className")%>"><input type="hidden" name="sessionId" value="<%=request.getParameter("sessionId")==null?"":request.getParameter("sessionId")%>"><button class="btn" type="submit">Export to CSV</button></form></div>
<table><thead><tr><th>Roll Number</th><th>Student</th><th>Class</th><th>Session</th><th>Date</th><th>Time</th><th>Method</th></tr></thead><tbody>
<% for (AttendanceRecord r : (List<AttendanceRecord>)request.getAttribute("records")) { %><tr><td><%=r.getRollNumber()%></td><td><%=r.getStudentName()%></td><td><%=r.getClassName()%></td><td><%=r.getSessionName()%></td><td><%=r.getAttendanceDate()%></td><td><%=r.getAttendanceTime()%></td><td><%=r.getScanMethod()%></td></tr><% } %>
</tbody></table></section></main></body></html>
