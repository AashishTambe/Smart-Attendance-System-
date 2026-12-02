package com.attendance.servlet;

import com.attendance.dao.UserDAO;
import com.attendance.model.User;
import com.attendance.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (req.getSession(false) != null && req.getSession(false).getAttribute("loggedUser") != null) {
            res.sendRedirect(req.getContextPath() + dashboardFor((User) req.getSession(false).getAttribute("loggedUser")));
            return;
        }
        if ("google".equals(req.getParameter("error"))) {
            req.setAttribute("error", "No authorized account found for this Google email. Please register or contact Admin.");
        }
        req.setAttribute("googleClientId", com.attendance.util.ConfigUtil.getGoogleClientId());
        req.getRequestDispatcher("/jsp/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        try {
            User user = email == null ? null : new UserDAO().authenticate(email.trim().toLowerCase());
            if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                req.setAttribute("error", "Invalid email or password");
                req.getRequestDispatcher("/jsp/login.jsp").forward(req, res);
                return;
            }
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute("loggedUser", user);
            session.setAttribute("role", user.getRole());
            session.setMaxInactiveInterval(30 * 60);
            res.sendRedirect(req.getContextPath() + dashboardFor(user));
        } catch (Exception exception) {
            throw new ServletException("Authentication failed", exception);
        }
    }

    private String dashboardFor(User user) {
        switch (user.getRole()) {
            case "ADMIN": return "/admin/dashboard";
            case "FACULTY": return "/faculty/dashboard";
            case "CLASS_TEACHER": return "/class-teacher/dashboard";
            case "STUDENT": return "/student/dashboard";
            default: throw new IllegalStateException("Unsupported user role: " + user.getRole());
        }
    }
}
