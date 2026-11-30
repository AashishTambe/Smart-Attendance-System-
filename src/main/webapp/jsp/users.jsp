<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.attendance.model.*,java.util.*" %>
<!doctype html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>User Management</title><link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css"></head><body>
<header class="topbar"><div><strong>Smart Attendance</strong></div><nav><a href="<%=request.getContextPath()%>/admin/dashboard">Dashboard</a><a href="<%=request.getContextPath()%>/logout">Logout</a></nav></header>
<main class="container"><h1>Users</h1>
<% if (session.getAttribute("flashError") != null) { %><div class="alert alert-error"><%=session.getAttribute("flashError")%></div><% session.removeAttribute("flashError"); } %>
<section class="card"><table><thead><tr><th>Name</th><th>Username</th><th>Role</th><th>Status</th><th>Action</th></tr></thead><tbody>
<% for (User u : (List<User>) request.getAttribute("users")) { %><tr><td><%=u.getFullName()%></td><td><%=u.getUsername()%></td><td><%=u.getRole()%></td><td><%=u.getStatus()%></td><td>
<button class="btn small" type="button" onclick="editUser('<%=u.getUserId()%>','<%=u.getFullName()%>','<%=u.getUsername()%>','<%=u.getRole()%>','<%=u.getStatus()%>')">Edit</button>
<form class="inline" method="post" action="<%=request.getContextPath()%>/admin/users"><input type="hidden" name="action" value="toggle"><input type="hidden" name="userId" value="<%=u.getUserId()%>"><input type="hidden" name="status" value="<%=u.getStatus()%>"><button class="btn small danger"><%= "ACTIVE".equals(u.getStatus())?"Deactivate":"Activate" %></button></form></td></tr><% } %>
</tbody></table></section>
<section class="card"><h2>User Form</h2><form class="grid-form" method="post" action="<%=request.getContextPath()%>/admin/users">
<input type="hidden" name="action" id="userAction" value="create"><input type="hidden" name="userId" id="userId" value="0">
<label>Full Name<input name="fullName" id="userFullName" required></label><label>Username<input name="username" id="username" required></label>
<label>Password (create/reset)<input type="password" name="password" id="password"></label><label>Role<select name="role" id="role"><option>FACULTY</option><option>ADMIN</option></select></label>
<label>Status<select name="status" id="userStatus"><option>ACTIVE</option><option>INACTIVE</option></select></label>
<button class="btn primary" type="submit">Save User</button></form></section></main>
<script>function editUser(id,name,username,role,status){document.getElementById('userAction').value='edit';document.getElementById('userId').value=id;document.getElementById('userFullName').value=name;document.getElementById('username').value=username;document.getElementById('role').value=role;document.getElementById('userStatus').value=status;document.getElementById('password').placeholder='Leave blank to keep password';}</script></body></html>
