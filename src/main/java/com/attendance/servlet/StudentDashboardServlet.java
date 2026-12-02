package com.attendance.servlet;

import com.attendance.dao.ClassroomDAO;
import com.attendance.dao.StudentDashboardDAO;
import com.attendance.dao.StudentDAO;
import com.attendance.model.AttendanceSummary;
import com.attendance.model.Student;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

@WebServlet("/student/dashboard")
public class StudentDashboardServlet extends HttpServlet {
    private final StudentDAO studentDAO = new StudentDAO();
    private final ClassroomDAO classroomDAO = new ClassroomDAO();
    private final StudentDashboardDAO dashboardDAO = new StudentDashboardDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        try {
            Student student = studentDAO.findByUserId(user.getUserId());
            if (student == null) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "No linked student record is available for this account");
                return;
            }
            Long classroomId = parseLong(req.getParameter("classroomId"));
            Integer month = parseMonth(req.getParameter("month"));
            AttendanceSummary overall = dashboardDAO.findOverallSummary(student.getStudentId());
            List<AttendanceSummary> classroomSummaries = dashboardDAO.findClassroomSummaries(student.getStudentId());
            List<AttendanceSummary> history = dashboardDAO.findHistory(student.getStudentId(), classroomId, month);
            req.setAttribute("student", student);
            req.setAttribute("overall", overall);
            req.setAttribute("classrooms", classroomSummaries);
            req.setAttribute("history", history);
            req.getRequestDispatcher("/jsp/student-dashboard.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException("Unable to load student dashboard", exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        String code = req.getParameter("joinCode");
        try {
            Student student = studentDAO.findByUserId(user.getUserId());
            if (student == null || !"ACTIVE".equals(student.getStatus())) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "Active student record required");
                return;
            }
            if (code == null || !code.trim().matches("[A-Za-z0-9]{6,8}")) {
                req.getSession().setAttribute("flashError", "Enter a valid classroom join code.");
            } else if (classroomDAO.findActiveByJoinCode(code.trim().toUpperCase()) == null) {
                req.getSession().setAttribute("flashError", "That classroom code is invalid or inactive.");
            } else if (classroomDAO.enrollStudent(code.trim().toUpperCase(), student.getStudentId())) {
                req.getSession().setAttribute("flashSuccess", "You joined the classroom.");
            } else {
                req.getSession().setAttribute("flashError", "Unable to join this classroom.");
            }
        } catch (SQLIntegrityConstraintViolationException exception) {
            req.getSession().setAttribute("flashError", "You are already enrolled in this classroom.");
        } catch (Exception exception) {
            throw new ServletException("Unable to join classroom", exception);
        }
        res.sendRedirect(req.getContextPath() + "/student/dashboard");
    }

    private Long parseLong(String value) {
        try { return value == null || value.isBlank() ? null : Long.valueOf(value); }
        catch (NumberFormatException exception) { return null; }
    }

    private Integer parseMonth(String value) {
        try {
            if (value == null || value.isBlank()) return null;
            int month = Integer.parseInt(value);
            return month >= 1 && month <= 12 ? month : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
