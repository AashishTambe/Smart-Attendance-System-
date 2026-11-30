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
        req.getRequestDispatcher("/jsp/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        try {
            User user = new UserDAO().authenticate(username);
            if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                req.setAttribute("error", "Invalid username or password");
                req.getRequestDispatcher("/jsp/login.jsp").forward(req, res);
                return;
            }
            HttpSession session = req.getSession();
            session.setAttribute("loggedUser", user);
            session.setAttribute("role", user.getRole());
            session.setMaxInactiveInterval(30 * 60);
            res.sendRedirect(req.getContextPath() + dashboardFor(user));
        } catch (Exception exception) {
            throw new ServletException("Authentication failed", exception);
        }
    }

    private String dashboardFor(User user) {
        return "ADMIN".equals(user.getRole()) ? "/admin/dashboard" : "/faculty/dashboard";
    }
}
