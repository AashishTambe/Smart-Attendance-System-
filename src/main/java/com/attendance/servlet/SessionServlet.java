package com.attendance.servlet;

import com.attendance.dao.AttendanceDAO;
import com.attendance.dao.SessionDAO;
import com.attendance.model.AttendanceSession;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.time.LocalDate;

@WebServlet({"/admin/dashboard", "/faculty/dashboard", "/sessions", "/sessions/*"})
public class SessionServlet extends HttpServlet {
    private final SessionDAO dao = new SessionDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        try {
            String path = req.getServletPath();
            if ("/admin/dashboard".equals(path)) {
                AttendanceDAO attendanceDAO = new AttendanceDAO();
                req.setAttribute("activeStudents", attendanceDAO.countActiveStudents());
                req.setAttribute("facultyCount", attendanceDAO.countFaculty());
                req.setAttribute("todaySessions", dao.totalToday());
                req.setAttribute("todayAttendance", attendanceDAO.countToday());
                req.setAttribute("sessions", dao.findAll());
                req.getRequestDispatcher("/jsp/admin-dashboard.jsp").forward(req, res);
            } else if ("/faculty/dashboard".equals(path)) {
                req.setAttribute("sessions", dao.findByCreator(user.getUserId()));
                req.getRequestDispatcher("/jsp/faculty-dashboard.jsp").forward(req, res);
            } else if ("/sessions".equals(path) && "list".equals(req.getParameter("mode"))) {
                req.setAttribute("sessions", "ADMIN".equals(user.getRole()) ? dao.findAll() : dao.findByCreator(user.getUserId()));
                req.getRequestDispatcher("/jsp/faculty-dashboard.jsp").forward(req, res);
            } else if (req.getPathInfo() != null && req.getPathInfo().startsWith("/scan/")) {
                long sessionId = Long.parseLong(req.getPathInfo().substring("/scan/".length()));
                AttendanceSession session = dao.findById(sessionId);
                if (session == null) {
                    res.sendError(404);
                    return;
                }
                if (!"ADMIN".equals(user.getRole()) && session.getCreatedBy() != user.getUserId()) {
                    res.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                req.setAttribute("session", session);
                req.setAttribute("records", new AttendanceDAO().findBySession(sessionId));
                req.getRequestDispatcher("/jsp/scan.jsp").forward(req, res);
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        String action = req.getParameter("action");
        try {
            if ("create".equals(action)) {
                AttendanceSession session = new AttendanceSession();
                session.setSessionName(req.getParameter("sessionName"));
                session.setSubjectName(req.getParameter("subjectName"));
                session.setClassName(req.getParameter("className"));
                if (isBlank(session.getSessionName()) || isBlank(session.getSubjectName())
                        || isBlank(session.getClassName()) || isBlank(req.getParameter("sessionDate"))) {
                    throw new ServletException("All session fields are required");
                }
                session.setSessionDate(LocalDate.parse(req.getParameter("sessionDate")));
                session.setCreatedBy(user.getUserId());
                long id = dao.create(session);
                res.sendRedirect(req.getContextPath() + "/sessions/scan/" + id);
            } else if ("close".equals(action)) {
                long sessionId = Long.parseLong(req.getParameter("sessionId"));
                AttendanceSession session = dao.findById(sessionId);
                if (session == null) {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                if (!"ADMIN".equals(user.getRole()) && session.getCreatedBy() != user.getUserId()) {
                    res.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                dao.close(sessionId);
                res.sendRedirect(req.getContextPath() + ("ADMIN".equals(user.getRole()) ? "/admin/dashboard" : "/faculty/dashboard"));
            }
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
