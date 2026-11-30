<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Student Management</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong></div><nav><a href="<%=request.getContextPath()%>/admin/dashboard">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1>Students</h1>
<% if (session.getAttribute("flashError") != null) { %><div class="alert alert-error"><%=session.getAttribute("flashError")%></div><% session.removeAttribute("flashError"); } %>
<section class="card toolbar"><form method="get" action="<%=request.getContextPath()%>/admin/students"><input name="search" placeholder="Search roll number, name or class"><button class="btn" type="submit">Search</button></form>
<button class="btn primary" type="button" onclick="document.getElementById('studentForm').reset();document.getElementById('studentForm').scrollIntoView()">Add Student</button></section>
<section class="card"><table><thead><tr><th>Roll Number</th><th>Name</th><th>Class</th><th>Department</th><th>Email</th><th>Status</th><th>Action</th></tr></thead><tbody>
<% for (Student s : (List<Student>) request.getAttribute("students")) { %>
<tr><td><%=s.getRollNumber()%></td><td><%=s.getFullName()%></td><td><%=s.getClassName()%></td><td><%=s.getDepartment()%></td><td><%=s.getEmail()==null?"":s.getEmail()%></td><td><%=s.getStatus()%></td><td>
<button class="btn small" type="button" onclick="editStudent('<%=s.getStudentId()%>','<%=s.getRollNumber()%>','<%=s.getFullName().replace("'","&#39;")%>','<%=s.getClassName()%>','<%=s.getDepartment()%>','<%=s.getEmail()==null?"":s.getEmail()%>','<%=s.getStatus()%>')">Edit</button>
<form class="inline" method="post" action="<%=request.getContextPath()%>/admin/students"><input type="hidden" name="action" value="toggle"><input type="hidden" name="rollNumber" value="<%=s.getRollNumber()%>"><button class="btn small danger" type="submit"><%= "ACTIVE".equals(s.getStatus())?"Deactivate":"Activate" %></button></form></td></tr><% } %>
</tbody></table></section>
<section class="card"><h2>Student Form</h2><form id="studentForm" class="grid-form" method="post" action="<%=request.getContextPath()%>/admin/students">
<input type="hidden" name="action" id="studentAction" value="create"><input type="hidden" name="studentId" id="studentId" value="0">
<label>Roll Number<input name="rollNumber" id="rollNumber" required></label><label>Full Name<input name="fullName" id="fullName" required></label>
<label>Class<input name="className" id="className" required></label><label>Department<input name="department" id="department" required></label>
<label>Email<input type="email" name="email" id="email"></label><label>Status<select name="status" id="status"><option>ACTIVE</option><option>INACTIVE</option></select></label>
<button class="btn primary" type="submit">Save Student</button></form></section>
</main><script>
function editStudent(id,roll,name,className,department,email,status){
 document.getElementById('studentAction').value='edit'; document.getElementById('studentId').value=id;
 document.getElementById('rollNumber').value=roll; document.getElementById('fullName').value=name;
 document.getElementById('className').value=className; document.getElementById('department').value=department;
 document.getElementById('email').value=email; document.getElementById('status').value=status;
 document.getElementById('studentForm').scrollIntoView();
}
</script></body></html>
