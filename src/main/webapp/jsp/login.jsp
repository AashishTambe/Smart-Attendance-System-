<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Smart Attendance - Login</title>
  <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<body class="login-body">
  <main class="login-card">
    <h1>Smart Attendance</h1>
    <% if (request.getAttribute("error") != null) { %>
      <div class="alert alert-error"><%=request.getAttribute("error")%></div>
    <% } %>
    <form method="post" action="<%=request.getContextPath()%>/login">
      <label>Username<input name="username" autocomplete="username" required></label>
      <label>Password<input name="password" type="password" autocomplete="current-password" required></label>
      <button class="btn primary" type="submit">Sign in</button>
    </form>
  </main>
</body>
</html>
