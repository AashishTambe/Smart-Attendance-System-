<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%! private String h(String value) {
    if (value == null) return "";
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
} %>
<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Student Registration</title>
  <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<body class="login-body">
  <main class="login-card">
    <h1>Student Registration</h1>
    <% if (request.getAttribute("error") != null) { %>
      <div class="alert alert-error" role="alert"><%=h((String) request.getAttribute("error"))%></div>
    <% } %>
    <form method="post" action="<%=request.getContextPath()%>/register" id="registerForm">
      <label for="fullName">Full Name
        <input id="fullName" name="full_name" type="text" maxlength="100" autocomplete="name"
               value="<%=h((String) request.getAttribute("fullName"))%>" required>
      </label>
      <label for="rollNumber">Roll Number
        <input id="rollNumber" name="roll_number" type="text" maxlength="50"
               value="<%=h((String) request.getAttribute("rollNumber"))%>" required>
        <small>Enter the exact roll number printed on your ID card barcode</small>
      </label>
      <label for="className">Class / Division
        <input id="className" name="class_name" type="text" maxlength="100" list="classList"
               value="<%=h((String) request.getAttribute("className"))%>" required>
        <datalist id="classList">
          <% List<String> classNames = (List<String>) request.getAttribute("classNames");
             if (classNames != null) {
                 for (String className : classNames) { %>
            <option value="<%=h(className)%>"></option>
          <%     }
             } %>
        </datalist>
      </label>
      <label for="department">Department
        <input id="department" name="department" type="text" maxlength="100"
               value="<%=h((String) request.getAttribute("department"))%>" required>
      </label>
      <label for="email">Email Address
        <input id="email" name="email" type="email" maxlength="150" autocomplete="email"
               value="<%=h((String) request.getAttribute("email"))%>" required>
      </label>
      <label for="newPassword">Password
        <input id="newPassword" name="password" type="password" autocomplete="new-password" required>
      </label>
      <ul class="password-checklist" aria-live="polite">
        <li data-rule="length">8+ characters</li>
        <li data-rule="upper">At least one uppercase letter</li>
        <li data-rule="lower">At least one lowercase letter</li>
        <li data-rule="digit">At least one number</li>
        <li data-rule="special">At least one special character</li>
      </ul>
      <label for="confirmPassword">Confirm Password
        <input id="confirmPassword" name="confirm_password" type="password"
               autocomplete="new-password" aria-describedby="passwordMatch" required>
      </label>
      <small id="passwordMatch" aria-live="polite">Passwords must match.</small>
      <button class="btn primary" type="submit">Register</button>
    </form>
    <p class="login-links">
      <a href="<%=request.getContextPath()%>/login">Already have an account? Sign in</a>
    </p>
  </main>
  <script>
    const passwordInput = document.getElementById('newPassword');
    const confirmInput = document.getElementById('confirmPassword');
    const matchMessage = document.getElementById('passwordMatch');
    const rules = {
      length: value => value.length >= 8,
      upper: value => /[A-Z]/.test(value),
      lower: value => /[a-z]/.test(value),
      digit: value => /\d/.test(value),
      special: value => /[^A-Za-z0-9]/.test(value)
    };

    function updatePasswordChecklist() {
      document.querySelectorAll('.password-checklist [data-rule]').forEach(item => {
        item.classList.toggle('valid', rules[item.dataset.rule](passwordInput.value));
      });
    }

    function updatePasswordMatch() {
      const matches = confirmInput.value.length > 0 && passwordInput.value === confirmInput.value;
      confirmInput.setCustomValidity(confirmInput.value && !matches ? 'Passwords do not match.' : '');
      matchMessage.textContent = matches ? 'Passwords match.' : 'Passwords must match.';
      matchMessage.classList.toggle('valid', matches);
    }

    passwordInput.addEventListener('input', () => {
      updatePasswordChecklist();
      updatePasswordMatch();
    });
    confirmInput.addEventListener('input', updatePasswordMatch);
  </script>
</body>
</html>
