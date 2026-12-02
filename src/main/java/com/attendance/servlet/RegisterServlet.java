package com.attendance.servlet;

import com.attendance.dao.StudentDAO;
import com.attendance.dao.StudentDAO.RegistrationResult;
import com.attendance.dao.UserDAO;
import com.attendance.model.Student;
import com.attendance.util.PasswordUtil;
import com.attendance.util.PasswordValidator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final StudentDAO studentDAO = new StudentDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        forwardToRegistration(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String fullName = trim(req.getParameter("full_name"));
        String rollNumber = trim(req.getParameter("roll_number"));
        String className = trim(req.getParameter("class_name"));
        String department = trim(req.getParameter("department"));
        String email = trim(req.getParameter("email")).toLowerCase(Locale.ROOT);
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirm_password");

        preserveFormValues(req, fullName, rollNumber, className, department, email);
        String validationError = validate(fullName, rollNumber, className, department, email,
                password, confirmPassword);
        if (validationError != null) {
            req.setAttribute("error", validationError);
            forwardToRegistration(req, res);
            return;
        }

        try {
            if (userDAO.emailExists(email)) {
                req.setAttribute("error", "This email is already registered. Please sign in.");
                forwardToRegistration(req, res);
                return;
            }

            Student existingStudent = studentDAO.findByRollNumber(rollNumber);
            if (existingStudent != null && existingStudent.getUserId() != null) {
                req.setAttribute("error", "This roll number is already registered.");
                forwardToRegistration(req, res);
                return;
            }

            RegistrationResult result = studentDAO.registerStudentAccount(fullName, rollNumber, className,
                    department, email, PasswordUtil.hashPassword(password));
            if (result == RegistrationResult.REGISTERED) {
                res.sendRedirect(req.getContextPath() + "/login?registered=true");
                return;
            }
            if (result == RegistrationResult.EMAIL_ALREADY_REGISTERED) {
                req.setAttribute("error", "This email is already registered. Please sign in.");
            } else {
                req.setAttribute("error", "This roll number is already registered.");
            }
            forwardToRegistration(req, res);
        } catch (SQLException exception) {
            throw new ServletException("Student registration failed", exception);
        }
    }

    private String validate(String fullName, String rollNumber, String className, String department,
                            String email, String password, String confirmPassword) {
        if (fullName.isEmpty() || rollNumber.isEmpty() || className.isEmpty() || department.isEmpty()
                || email.isEmpty() || password == null || password.isEmpty()
                || confirmPassword == null || confirmPassword.isEmpty()) {
            return "All fields are required.";
        }
        if (fullName.length() > 100 || rollNumber.length() > 50 || className.length() > 100
                || department.length() > 100 || email.length() > 150) {
            return "One or more fields exceed the maximum allowed length.";
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return "Enter a valid email address.";
        }
        if (!password.equals(confirmPassword)) {
            return "Passwords do not match.";
        }
        List<String> passwordErrors = PasswordValidator.validate(password);
        return passwordErrors.isEmpty() ? null : String.join(" ", passwordErrors);
    }

    private void preserveFormValues(HttpServletRequest req, String fullName, String rollNumber,
                                    String className, String department, String email) {
        req.setAttribute("fullName", fullName);
        req.setAttribute("rollNumber", rollNumber);
        req.setAttribute("className", className);
        req.setAttribute("department", department);
        req.setAttribute("email", email);
    }

    private void forwardToRegistration(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        try {
            req.setAttribute("classNames", studentDAO.findDistinctClassNames());
        } catch (SQLException exception) {
            throw new ServletException("Unable to load available classes", exception);
        }
        req.getRequestDispatcher("/jsp/register.jsp").forward(req, res);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
