package com.attendance.servlet;

import com.attendance.dao.UserDAO;
import com.attendance.dao.StudentDAO;
import com.attendance.model.User;
import com.attendance.model.Student;
import com.attendance.util.PasswordUtil;
import com.attendance.util.PasswordValidator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.List;

@WebServlet("/admin/users")
public class UserServlet extends HttpServlet {
    private final UserDAO dao = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            req.setAttribute("users", dao.findAll());
            req.getRequestDispatcher("/jsp/users.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("toggle".equals(action)) {
                long id = Long.parseLong(req.getParameter("userId"));
                String status = "ACTIVE".equals(req.getParameter("status")) ? "INACTIVE" : "ACTIVE";
                dao.setStatus(id, status);
            } else if ("create".equals(action) || "edit".equals(action)) {
                User user = new User();
                user.setUserId(parseLong(req.getParameter("userId")));
                user.setFullName(req.getParameter("fullName") == null ? null : req.getParameter("fullName").trim());
                user.setEmail(req.getParameter("email") == null ? null : req.getParameter("email").trim().toLowerCase());
                user.setRole(req.getParameter("role"));
                user.setAssignedClass(req.getParameter("assignedClass"));
                user.setStatus(req.getParameter("status"));
                String password = req.getParameter("password");
                String error = validateUser(user, action, password);
                if (error == null && "create".equals(action) && "STUDENT".equals(user.getRole())) {
                    Student student = new StudentDAO().findByEmail(user.getEmail());
                    if (student == null || !"ACTIVE".equals(student.getStatus()) || student.getUserId() != null) {
                        error = "An active, unlinked student record with this email is required";
                    }
                }
                if (error == null && dao.emailExists(user.getEmail(), user.getUserId())) {
                    error = "An account with that email already exists";
                }
                if (error != null) {
                    req.getSession().setAttribute("flashError", error);
                    res.sendRedirect(req.getContextPath() + "/admin/users");
                    return;
                }
                if ("edit".equals(action)) {
                    if (!dao.update(user)) {
                        throw new ServletException("User account no longer exists");
                    }
                    if (!isBlank(password)) dao.updatePassword(user.getUserId(), PasswordUtil.hashPassword(password));
                } else {
                    user.setPasswordHash(PasswordUtil.hashPassword(password));
                    dao.create(user);
                }
            } else {
                res.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unsupported user action");
                return;
            }
            res.sendRedirect(req.getContextPath() + "/admin/users");
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private String validateUser(User user, String action, String password) {
        if (isBlank(user.getFullName()) || isBlank(user.getEmail()) || isBlank(user.getRole()) || isBlank(user.getStatus())) {
            return "Name, email, role and status are required";
        }
        if (!user.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) return "Enter a valid email address";
        if (!List.of("ADMIN", "FACULTY", "CLASS_TEACHER", "STUDENT").contains(user.getRole())) {
            return "Select a valid role";
        }
        if (!List.of("ACTIVE", "INACTIVE").contains(user.getStatus())) return "Select a valid account status";
        if ("CLASS_TEACHER".equals(user.getRole()) && isBlank(user.getAssignedClass())) {
            return "Assigned class is required for a Class Teacher";
        }
        if (!"CLASS_TEACHER".equals(user.getRole())) user.setAssignedClass(null);
        if ("create".equals(action) && isBlank(password)) return "Password is required for a new user";
        if (!isBlank(password) && !PasswordValidator.isValid(password)) {
            return String.join(" ", PasswordValidator.validate(password));
        }
        return null;
    }

    private long parseLong(String value) {
        try { return Long.parseLong(value); } catch (Exception exception) { return 0; }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
