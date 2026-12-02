<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Class Teacher Dashboard</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Class Teacher &middot; <%=h(request.getAttribute("assignedClass"))%></span></div>
<nav><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1>Class Attendance Overview</h1>
<section class="card"><form class="grid-form" method="get" action="<%=request.getContextPath()%>/class-teacher/dashboard">
<label>Month<select name="month"><% for (int month = 1; month <= 12; month++) { %>
<option value="<%=month%>" <%=Integer.valueOf(month).equals(request.getAttribute("selectedMonth"))?"selected":""%>><%=java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)%></option><% } %></select></label>
<label>Year<input type="number" name="year" min="2000" max="2200" value="<%=request.getAttribute("selectedYear")%>"></label>
<label>Subject / Classroom<select name="classroomId"><option value="">All Subjects / Classrooms</option>
<% for (Classroom c : (List<Classroom>)request.getAttribute("classrooms")) { %>
<option value="<%=c.getClassroomId()%>" <%=String.valueOf(c.getClassroomId()).equals(String.valueOf(request.getAttribute("selectedClassroomId")))?"selected":""%>><%=h(c.getSubjectName())%> &mdash; <%=h(c.getClassroomName())%></option><% } %>
</select></label>
<label>Search Roll Number / Name<input name="search" value="<%=h(request.getAttribute("search"))%>"></label>
<label class="inline-label"><input type="checkbox" name="defaulters" value="true" <%=Boolean.TRUE.equals(request.getAttribute("defaultersOnly"))?"checked":""%>> Defaulters below 75%</label>
<button class="btn primary" type="submit">Apply Filters</button></form></section>
<section class="card"><div class="toolbar"><h2>Student-wise Attendance Matrix</h2>
<button type="button" class="btn" id="exportClassReport">Export Class Report to CSV</button></div>
<table><thead><tr><th>Roll Number</th><th>Student</th>
<% for (Classroom c : (List<Classroom>)request.getAttribute("columns")) { %><th><%=h(c.getSubjectName())%><br><small><%=h(c.getClassroomName())%></small></th><% } %>
<th>Overall Average</th></tr></thead><tbody>
<% for (ClassTeacherRow row : (List<ClassTeacherRow>)request.getAttribute("rows")) { %>
<tr><td><%=h(row.getStudent().getRollNumber())%></td><td><%=h(row.getStudent().getFullName())%></td>
<% for (AttendanceSummary cell : row.getClassrooms()) { %><td>
<% if ("NOT_ENROLLED".equals(cell.getStatus())) { %>&mdash;<% } else { %>
<%=cell.getAttendedSessions()%>/<%=cell.getTotalSessions()%> (<%=cell.getAttendancePercentage()%>%)
<% } %></td><% } %>
<td class="<%=row.getOverallPercentage()<75?"below-target":""%>"><%=row.getAttendedSessions()%>/<%=row.getTotalSessions()%> (<%=row.getOverallPercentage()%>%)</td></tr>
<% } %></tbody></table>
<% if (((List<ClassTeacherRow>)request.getAttribute("rows")).isEmpty()) { %><p>No students match the selected filters.</p><% } %>
</section>
<section class="chart-grid">
<article class="card"><h2>Subject-wise Average Attendance</h2><canvas id="subjectChart"></canvas></article>
<article class="card"><h2>Student-wise Overall Attendance</h2><canvas id="studentChart"></canvas></article>
</section></main>
<script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
<script>
const contextPath = '<%=request.getContextPath()%>';
const subjectData = <%=request.getAttribute("subjectChartData")%>;
const studentData = <%=request.getAttribute("studentChartData")%>;
function colors(values) {
  return values.map(value => value >= 75 ? '#198754' : value >= 60 ? '#fd7e14' : '#dc3545');
}
new Chart(document.getElementById('subjectChart'), {
  type: 'bar',
  data: {labels: subjectData.labels, datasets: [{label: 'Average attendance %',
    data: subjectData.values, backgroundColor: colors(subjectData.values)}]},
  options: {scales: {y: {min: 0, max: 100}}}
});
new Chart(document.getElementById('studentChart'), {
  type: 'bar',
  data: {labels: studentData.labels, datasets: [{label: 'Overall attendance %',
    data: studentData.values, backgroundColor: colors(studentData.values)}]},
  options: {scales: {y: {min: 0, max: 100}}}
});
document.getElementById('exportClassReport').addEventListener('click', () => {
  const params = new URLSearchParams(new FormData(document.querySelector('form')));
  params.set('format', 'csv');
  window.location.href = contextPath + '/class-teacher/dashboard?' + params.toString();
});
</script></body></html>
