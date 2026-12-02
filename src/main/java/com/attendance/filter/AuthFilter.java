package com.attendance.filter;

import com.attendance.model.User;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebFilter(urlPatterns = {"/admin/*", "/faculty/*", "/class-teacher/*", "/student/*",
        "/api/*", "/attendance/*", "/reports", "/reports/*", "/sessions", "/sessions/*",
        "/register", "/jsp/register.jsp"})
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getServletPath();
        if (path.equals("/register") || path.equals("/jsp/register.jsp")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedUser");
        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String role = user.getRole();
        boolean forbidden = (path.startsWith("/admin/") && !"ADMIN".equals(role))
                || (path.startsWith("/faculty/") && !"FACULTY".equals(role) && !"ADMIN".equals(role))
                || (path.startsWith("/class-teacher/") && !"CLASS_TEACHER".equals(role) && !"ADMIN".equals(role))
                || (path.startsWith("/student/") && !"STUDENT".equals(role) && !"ADMIN".equals(role))
                || ((path.equals("/reports") || path.startsWith("/reports/"))
                    && !"ADMIN".equals(role) && !"FACULTY".equals(role))
                || (path.startsWith("/sessions") && !"ADMIN".equals(role) && !"FACULTY".equals(role))
                || (path.startsWith("/attendance/") && !"ADMIN".equals(role) && !"FACULTY".equals(role))
                || (path.startsWith("/api/") && !"ADMIN".equals(role) && !"FACULTY".equals(role));
        if (forbidden) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }
}
