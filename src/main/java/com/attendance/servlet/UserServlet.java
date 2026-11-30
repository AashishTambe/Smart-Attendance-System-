package com.attendance.servlet;

import com.attendance.dao.UserDAO;
import com.attendance.model.User;
import com.attendance.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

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
            } else {
                User user = new User();
                user.setUserId(parseLong(req.getParameter("userId")));
                user.setFullName(req.getParameter("fullName"));
                user.setUsername(req.getParameter("username"));
                user.setRole(req.getParameter("role"));
                user.setStatus(req.getParameter("status"));
                if (isBlank(user.getFullName()) || isBlank(user.getUsername())
                        || isBlank(user.getRole()) || isBlank(user.getStatus())) {
                    req.getSession().setAttribute("flashError", "Name, username, role and status are required");
                } else if ("create".equals(action) && isBlank(req.getParameter("password"))) {
                    req.getSession().setAttribute("flashError", "Password is required for a new user");
                } else if (dao.usernameExists(user.getUsername().trim(), user.getUserId())) {
                    req.getSession().setAttribute("flashError", "Duplicate username");
                } else if ("edit".equals(action)) {
                    user.setFullName(user.getFullName().trim());
                    user.setUsername(user.getUsername().trim());
                    dao.update(user);
                    if (req.getParameter("password") != null && !req.getParameter("password").isBlank()) {
                        dao.updatePassword(user.getUserId(), PasswordUtil.hashPassword(req.getParameter("password")));
                    }
                } else {
                    user.setFullName(user.getFullName().trim());
                    user.setUsername(user.getUsername().trim());
                    user.setPasswordHash(PasswordUtil.hashPassword(req.getParameter("password").trim()));
                    dao.create(user);
                }
            }
            res.sendRedirect(req.getContextPath() + "/admin/users");
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private long parseLong(String value) {
        try { return Long.parseLong(value); } catch (Exception exception) { return 0; }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
