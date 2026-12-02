<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Faculty Dashboard</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Faculty</span></div><nav><a href="<%=request.getContextPath()%>/reports">Reports</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container">
<h1>Faculty Dashboard</h1>
<% if (session.getAttribute("flashError") != null) { %><div class="alert alert-error"><%=h(session.getAttribute("flashError"))%></div><% session.removeAttribute("flashError"); } %>
<% if (session.getAttribute("flashSuccess") != null) { %><div class="alert alert-success"><%=h(session.getAttribute("flashSuccess"))%></div><% session.removeAttribute("flashSuccess"); } %>
<section class="card"><h2>Create a Classroom</h2>
<form class="grid-form" method="post" action="<%=request.getContextPath()%>/faculty/classrooms">
<label>Classroom Name<input name="classroomName" placeholder="Database Systems - Sem 1" required></label>
<label>Subject Name<input name="subjectName" required></label>
<label>Class / Division<input name="className" placeholder="MCA-FY-A" required></label>
<button class="btn primary" type="submit">Create Classroom</button></form></section>
<section class="classroom-grid">
<% for (Classroom c : (List<Classroom>) request.getAttribute("classrooms")) { %>
<article class="card classroom-card">
<div class="classroom-heading"><h2><%=h(c.getClassroomName())%></h2><span><%=h(c.getSubjectName())%></span></div>
<p>Class: <strong><%=h(c.getClassName())%></strong></p>
<p>Enrolled students: <strong><%=c.getEnrolledStudentCount()%></strong></p>
<div class="join-code"><span>Join Code</span><strong><%=h(c.getJoinCode())%></strong>
<button type="button" class="btn small copy-code" data-code="<%=h(c.getJoinCode())%>">Copy Code</button></div>
<p><a class="btn small" href="<%=request.getContextPath()%>/faculty/classrooms/<%=c.getClassroomId()%>">View roster</a></p>
<form class="grid-form start-class-form" method="post" action="<%=request.getContextPath()%>/sessions">
<input type="hidden" name="action" value="create"><input type="hidden" name="classroomId" value="<%=c.getClassroomId()%>">
<label>Session Name<input name="sessionName" required></label>
<label>Date<input type="date" name="sessionDate" value="<%=java.time.LocalDate.now()%>" required></label>
<button class="btn primary" type="submit">Start Attendance</button></form>
</article>
<% } %>
</section>
<section class="card"><h2>Start a Session Without a Classroom</h2>
<form class="grid-form" method="post" action="<%=request.getContextPath()%>/sessions">
<input type="hidden" name="action" value="create">
<label>Session Name<input name="sessionName" required></label><label>Subject<input name="subjectName" required></label>
<label>Class<input name="className" required></label>
<label>Date<input type="date" name="sessionDate" value="<%=java.time.LocalDate.now()%>" required></label>
<button class="btn primary" type="submit">Create &amp; Open Scanner</button></form></section>
<section class="card"><h2>My Sessions</h2><table><thead><tr><th>Name</th><th>Subject</th><th>Class</th><th>Date</th><th>Status</th><th>Action</th></tr></thead><tbody>
<% for (AttendanceSession s : (List<AttendanceSession>) request.getAttribute("sessions")) { %>
<tr><td><%=h(s.getSessionName())%></td><td><%=h(s.getSubjectName())%></td><td><%=h(s.getClassName())%></td><td><%=s.getSessionDate()%></td><td><%=h(s.getStatus())%></td><td>
<% if ("OPEN".equals(s.getStatus())) { %><a class="btn small" href="<%=request.getContextPath()%>/sessions/scan/<%=s.getSessionId()%>">Resume</a>
<form class="inline" method="post" action="<%=request.getContextPath()%>/sessions"><input type="hidden" name="action" value="close"><input type="hidden" name="sessionId" value="<%=s.getSessionId()%>"><button class="btn small danger" type="submit">Close</button></form>
<% } else { %><span>Closed</span><% } %></td></tr><% } %>
</tbody></table></section></main>
<script>
document.querySelectorAll('.copy-code').forEach(button => button.addEventListener('click', async () => {
  try {
    await navigator.clipboard.writeText(button.dataset.code);
    button.textContent = 'Copied';
    setTimeout(() => button.textContent = 'Copy Code', 1500);
  } catch (error) {
    window.prompt('Copy this classroom code:', button.dataset.code);
  }
}));
</script></body></html>
