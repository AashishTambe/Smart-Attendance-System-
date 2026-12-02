<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Monthly Attendance Reports</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong><span>Monthly Reports</span></div>
<nav><a href="<%=request.getContextPath()%>/<%= "ADMIN".equals(session.getAttribute("role"))?"admin/dashboard":"faculty/dashboard" %>">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container" id="reportApp" data-context="<%=request.getContextPath()%>">
<h1>Monthly Attendance Report</h1>
<section class="card"><form class="grid-form" id="reportFilters">
<label>Classroom<select id="classroomId" required>
<% for (Classroom c : (List<Classroom>) request.getAttribute("classrooms")) { %>
<option value="<%=c.getClassroomId()%>" <%=String.valueOf(c.getClassroomId()).equals(String.valueOf(request.getAttribute("selectedClassroomId")))?"selected":""%>><%=h(c.getClassroomName())%> &mdash; <%=h(c.getSubjectName())%> (<%=h(c.getClassName())%>)</option>
<% } %></select></label>
<label>Month<select id="month">
<% for (int month = 1; month <= 12; month++) { %><option value="<%=month%>" <%=Integer.valueOf(month).equals(request.getAttribute("selectedMonth"))?"selected":""%>><%=java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)%></option><% } %>
</select></label>
<label>Year<input type="number" id="year" min="2000" max="2200" value="<%=request.getAttribute("selectedYear")%>" required></label>
<button class="btn primary" type="submit">Update Report</button></form>
<p id="reportError" class="alert alert-error" hidden role="alert"></p></section>
<section class="card"><div class="toolbar"><h2>Student Attendance</h2>
<form method="post" action="<%=request.getContextPath()%>/reports" id="exportForm">
<input type="hidden" name="classroomId"><input type="hidden" name="month"><input type="hidden" name="year">
<button class="btn" type="submit">Export CSV</button></form></div>
<table><thead><tr><th>Roll Number</th><th>Student Name</th><th>Sessions Held</th><th>Attended</th><th>Missed</th><th>Attendance</th></tr></thead>
<tbody id="studentRows"><tr><td colspan="6">Select a classroom to load the report.</td></tr></tbody></table></section>
<section class="chart-grid">
<article class="card"><h2>Student Average Attendance (%)</h2><canvas id="studentChart"></canvas><p class="chart-hint">Attendance below the 75% target is flagged in red/orange.</p></article>
<article class="card"><h2>Daily Attendance Trend</h2><canvas id="trendChart"></canvas><p class="chart-hint">Present scans by session date.</p></article>
</section></main>
<script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
<script>
const app = document.getElementById('reportApp');
const contextPath = app.dataset.context;
const filters = document.getElementById('reportFilters');
const exportForm = document.getElementById('exportForm');
const studentRows = document.getElementById('studentRows');
const reportError = document.getElementById('reportError');
let studentChart;
let trendChart;

function currentParams() {
  return new URLSearchParams({
    classroomId: document.getElementById('classroomId').value,
    month: document.getElementById('month').value,
    year: document.getElementById('year').value
  });
}

function appendCell(row, value) {
  const cell = document.createElement('td');
  cell.textContent = value;
  row.appendChild(cell);
  return cell;
}

async function loadReport() {
  const params = currentParams();
  exportForm.elements.classroomId.value = params.get('classroomId');
  exportForm.elements.month.value = params.get('month');
  exportForm.elements.year.value = params.get('year');
  if (!params.get('classroomId')) {
    studentRows.innerHTML = '<tr><td colspan="6">No classrooms are available.</td></tr>';
    return;
  }
  reportError.hidden = true;
  try {
    const response = await fetch(contextPath + '/api/reports/faculty-analytics?' + params.toString(),
      {headers: {'Accept': 'application/json'}});
    if (!response.ok) throw new Error('Report request failed (' + response.status + ').');
    const data = await response.json();
    renderRows(data.students || []);
    renderCharts(data.students || [], data.trend || []);
  } catch (error) {
    reportError.textContent = error.message || 'Unable to load attendance report.';
    reportError.hidden = false;
  }
}

function renderRows(students) {
  studentRows.replaceChildren();
  if (students.length === 0) {
    studentRows.innerHTML = '<tr><td colspan="6">No enrolled students found for this classroom.</td></tr>';
    return;
  }
  students.forEach(student => {
    const row = document.createElement('tr');
    appendCell(row, student.rollNumber);
    appendCell(row, student.studentName);
    appendCell(row, student.totalSessions);
    appendCell(row, student.attended);
    appendCell(row, student.missed);
    const attendance = appendCell(row, Number(student.percentage).toFixed(2) + '%');
    if (student.percentage < 75) attendance.className = 'below-target';
    studentRows.appendChild(row);
  });
}

function renderCharts(students, trend) {
  if (studentChart) studentChart.destroy();
  if (trendChart) trendChart.destroy();
  studentChart = new Chart(document.getElementById('studentChart'), {
    type: 'bar',
    data: {
      labels: students.map(item => item.rollNumber + ' | ' + item.studentName),
      datasets: [{
        label: 'Attendance %',
        data: students.map(item => item.percentage),
        backgroundColor: students.map(item => item.percentage >= 75 ? '#198754'
          : item.percentage >= 60 ? '#fd7e14' : '#dc3545')
      }]
    },
    options: {scales: {y: {min: 0, max: 100, title: {display: true, text: 'Attendance %'}}},
      plugins: {tooltip: {callbacks: {label: item => item.raw + '% (75% target)'}}}}
  });
  trendChart = new Chart(document.getElementById('trendChart'), {
    type: 'line',
    data: {labels: trend.map(item => item.date), datasets: [{
      label: 'Present scans', data: trend.map(item => item.present), borderColor: '#2563eb',
      backgroundColor: '#2563eb33', fill: true, tension: .2
    }]},
    options: {scales: {y: {beginAtZero: true, ticks: {precision: 0}}}}
  });
}

filters.addEventListener('submit', event => { event.preventDefault(); loadReport(); });
document.getElementById('classroomId').addEventListener('change', loadReport);
document.getElementById('month').addEventListener('change', loadReport);
document.getElementById('year').addEventListener('change', loadReport);
loadReport();
</script></body></html>
