<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<%! private String h(Object value) {
    if (value == null) return "";
    return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
} %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>User Management</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong></div><nav><a href="<%=request.getContextPath()%>/admin/dashboard">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1>Users</h1>
<% if (session.getAttribute("flashError") != null) { %><div class="alert alert-error"><%=h(session.getAttribute("flashError"))%></div><% session.removeAttribute("flashError"); } %>
<section class="card"><table><thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Assigned Class</th><th>Status</th><th>Action</th></tr></thead><tbody>
<% for (User u : (List<User>) request.getAttribute("users")) { %><tr><td><%=h(u.getFullName())%></td><td><%=h(u.getEmail())%></td><td><%=h(u.getRole())%></td><td><%=h(u.getAssignedClass())%></td><td><%=h(u.getStatus())%></td><td>
<button class="btn small edit-user" type="button" data-id="<%=u.getUserId()%>" data-name="<%=h(u.getFullName())%>" data-email="<%=h(u.getEmail())%>" data-role="<%=h(u.getRole())%>" data-class="<%=h(u.getAssignedClass())%>" data-status="<%=h(u.getStatus())%>">Edit</button>
<form class="inline" method="post" action="<%=request.getContextPath()%>/admin/users"><input type="hidden" name="action" value="toggle"><input type="hidden" name="userId" value="<%=u.getUserId()%>"><input type="hidden" name="status" value="<%=h(u.getStatus())%>"><button class="btn small danger" type="submit"><%= "ACTIVE".equals(u.getStatus())?"Deactivate":"Activate" %></button></form></td></tr><% } %>
</tbody></table></section>
<section class="card"><h2>User Form</h2><form class="grid-form" method="post" action="<%=request.getContextPath()%>/admin/users">
<input type="hidden" name="action" id="userAction" value="create"><input type="hidden" name="userId" id="userId" value="0">
<label>Full Name<input name="fullName" id="userFullName" required></label>
<label>Email<input type="email" name="email" id="userEmail" required></label>
<label>Password (create/reset)<input type="password" name="password" id="userPassword" autocomplete="new-password"></label>
<ul class="password-checklist" aria-live="polite">
<li data-rule="length">At least 8 characters</li><li data-rule="upper">One uppercase letter</li>
<li data-rule="lower">One lowercase letter</li><li data-rule="digit">One digit</li><li data-rule="special">One special character</li></ul>
<label>Role<select name="role" id="role"><option>FACULTY</option><option>ADMIN</option><option>CLASS_TEACHER</option><option>STUDENT</option></select></label>
<label id="assignedClassField">Assigned Class<input name="assignedClass" id="assignedClass"></label>
<label>Status<select name="status" id="userStatus"><option>ACTIVE</option><option>INACTIVE</option></select></label>
<button class="btn primary" type="submit">Save User</button></form></section></main>
<script>
const actionField = document.getElementById('userAction');
const passwordField = document.getElementById('userPassword');
const roleField = document.getElementById('role');
function toggleClassField() {
  document.getElementById('assignedClassField').hidden = roleField.value !== 'CLASS_TEACHER';
}
roleField.addEventListener('change', toggleClassField);
toggleClassField();
document.querySelectorAll('.edit-user').forEach(button => button.addEventListener('click', () => {
  actionField.value = 'edit';
  document.getElementById('userId').value = button.dataset.id;
  document.getElementById('userFullName').value = button.dataset.name;
  document.getElementById('userEmail').value = button.dataset.email;
  roleField.value = button.dataset.role;
  document.getElementById('assignedClass').value = button.dataset.class || '';
  document.getElementById('userStatus').value = button.dataset.status;
  passwordField.value = '';
  passwordField.placeholder = 'Leave blank to keep password';
  toggleClassField();
}));
const rules = {
  length: value => value.length >= 8,
  upper: value => /[A-Z]/.test(value),
  lower: value => /[a-z]/.test(value),
  digit: value => /\d/.test(value),
  special: value => /[^A-Za-z0-9]/.test(value)
};
passwordField.addEventListener('input', () => document.querySelectorAll('.password-checklist [data-rule]')
  .forEach(item => item.classList.toggle('valid', rules[item.dataset.rule](passwordField.value))));
</script></body></html>
