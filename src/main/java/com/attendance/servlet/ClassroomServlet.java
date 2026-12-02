package com.attendance.servlet;

import com.attendance.dao.ClassroomDAO;
import com.attendance.model.Classroom;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/faculty/classrooms/*")
public class ClassroomServlet extends HttpServlet {
    private final ClassroomDAO dao = new ClassroomDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() < 2) {
            res.sendRedirect(req.getContextPath() + "/faculty/dashboard");
            return;
        }
        try {
            long classroomId = Long.parseLong(pathInfo.substring(1));
            Classroom classroom = dao.findById(classroomId);
            User user = (User) req.getSession().getAttribute("loggedUser");
            if (classroom == null) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (!"ADMIN".equals(user.getRole()) && classroom.getFacultyId() != user.getUserId()) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            req.setAttribute("classroom", classroom);
            req.setAttribute("roster", dao.findRoster(classroomId));
            req.getRequestDispatcher("/jsp/classroom-roster.jsp").forward(req, res);
        } catch (NumberFormatException exception) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (Exception exception) {
            throw new ServletException("Unable to load classroom roster", exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        Classroom classroom = new Classroom();
        classroom.setClassroomName(req.getParameter("classroomName"));
        classroom.setSubjectName(req.getParameter("subjectName"));
        classroom.setClassName(req.getParameter("className"));
        classroom.setFacultyId(user.getUserId());
        if (isBlank(classroom.getClassroomName()) || isBlank(classroom.getSubjectName())
                || isBlank(classroom.getClassName())) {
            req.getSession().setAttribute("flashError", "Classroom name, subject and class are required.");
            res.sendRedirect(req.getContextPath() + "/faculty/dashboard");
            return;
        }
        try {
            dao.create(classroom);
            req.getSession().setAttribute("flashSuccess", "Classroom created. Join code: " + classroom.getJoinCode());
            res.sendRedirect(req.getContextPath() + "/faculty/dashboard");
        } catch (Exception exception) {
            throw new ServletException("Unable to create classroom", exception);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
