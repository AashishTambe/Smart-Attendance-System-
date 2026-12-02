<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%! private String h(String value) {
    if (value == null) return "";
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
} %>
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
    <% if ("true".equals(request.getParameter("registered"))) { %>
      <div class="alert alert-success" role="status">
        Registration successful! Please sign in with your email and password.
      </div>
    <% } %>
    <form method="post" action="<%=request.getContextPath()%>/login">
      <label>Email<input type="email" name="email" autocomplete="username" required></label>
      <label>Password<input name="password" type="password" autocomplete="current-password" required></label>
      <button class="btn primary" type="submit">Sign in</button>
    </form>
    <p class="login-links"><a href="<%=request.getContextPath()%>/register">New student? Register here</a></p>
    <% String clientId = (String) request.getAttribute("googleClientId"); %>
    <% if (clientId != null && !clientId.isBlank()) { %>
      <div class="google-login">
        <div id="g_id_onload"
             data-client_id="<%=h(clientId)%>"
             data-callback="submitGoogleCredential"
             data-auto_prompt="false"></div>
        <div class="g_id_signin" data-type="standard" data-size="large"
             data-theme="outline" data-text="signin_with" data-shape="rectangular"
             data-logo_alignment="left"></div>
      </div>
      <form id="googleForm" method="post" action="<%=request.getContextPath()%>/auth/google" hidden>
        <input type="hidden" name="credential" id="googleCredential">
      </form>
      <script>
        function submitGoogleCredential(response) {
          document.getElementById('googleCredential').value = response.credential;
          document.getElementById('googleForm').submit();
        }
      </script>
      <script src="https://accounts.google.com/gsi/client" async defer></script>
    <% } %>
  </main>
</body>
</html>
