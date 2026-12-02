package com.attendance.servlet;

import com.attendance.dao.ReportDAO;
import com.attendance.model.AttendanceSummary;
import com.attendance.model.Classroom;
import com.attendance.model.DailyAttendance;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

@WebServlet({"/reports", "/api/reports/faculty-analytics"})
public class ReportServlet extends HttpServlet {
    private final ReportDAO dao = new ReportDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if ("/api/reports/faculty-analytics".equals(req.getServletPath())) {
            writeAnalytics(req, res);
            return;
        }
        User user = (User) req.getSession().getAttribute("loggedUser");
        try {
            List<Classroom> classrooms = dao.findClassrooms(user.getUserId(), "ADMIN".equals(user.getRole()));
            int month = parseMonth(req.getParameter("month"), LocalDate.now().getMonthValue());
            int year = parseYear(req.getParameter("year"), LocalDate.now().getYear());
            Long classroomId = parseLong(req.getParameter("classroomId"));
            if (classroomId == null && !classrooms.isEmpty()) classroomId = classrooms.get(0).getClassroomId();
            if (classroomId != null && !containsClassroom(classrooms, classroomId)) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            req.setAttribute("classrooms", classrooms);
            req.setAttribute("selectedClassroomId", classroomId);
            req.setAttribute("selectedMonth", month);
            req.setAttribute("selectedYear", year);
            req.getRequestDispatcher("/jsp/faculty-reports.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException("Unable to load attendance reports", exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        Long classroomId = parseLong(req.getParameter("classroomId"));
        int month = parseMonth(req.getParameter("month"), LocalDate.now().getMonthValue());
        int year = parseYear(req.getParameter("year"), LocalDate.now().getYear());
        if (classroomId == null) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "A classroom is required");
            return;
        }
        try {
            if (!canAccessClassroom(user, classroomId)) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            res.setContentType("text/csv; charset=UTF-8");
            res.setHeader("Content-Disposition", "attachment; filename=\"monthly-attendance.csv\"");
            try (PrintWriter out = res.getWriter()) {
                out.println("Roll Number,Student Name,Total Sessions Held,Sessions Attended,Sessions Missed,Attendance Percentage");
                for (AttendanceSummary row : dao.findMonthlyClassroomReport(classroomId, month, year)) {
                    out.printf("%s,%s,%d,%d,%d,%.2f%%%n", csv(row.getRollNumber()), csv(row.getStudentName()),
                            row.getTotalSessions(), row.getAttendedSessions(), row.getMissedSessions(),
                            row.getAttendancePercentage());
                }
            }
        } catch (Exception exception) {
            throw new IOException("Unable to export monthly attendance report", exception);
        }
    }

    private void writeAnalytics(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        Long classroomId = parseLong(req.getParameter("classroomId"));
        if (classroomId == null) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "A classroom is required");
            return;
        }
        try {
            if (!canAccessClassroom(user, classroomId)) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            int month = parseMonth(req.getParameter("month"), LocalDate.now().getMonthValue());
            int year = parseYear(req.getParameter("year"), LocalDate.now().getYear());
            List<AttendanceSummary> students = dao.findMonthlyClassroomReport(classroomId, month, year);
            List<DailyAttendance> trend = dao.findDailyTrend(classroomId, month, year);
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            try (PrintWriter out = res.getWriter()) {
                out.print("{\"students\":[");
                for (int i = 0; i < students.size(); i++) {
                    AttendanceSummary row = students.get(i);
                    if (i > 0) out.print(",");
                    out.print("{\"rollNumber\":\"" + json(row.getRollNumber()) + "\",\"studentName\":\""
                            + json(row.getStudentName()) + "\",\"totalSessions\":" + row.getTotalSessions()
                            + ",\"attended\":" + row.getAttendedSessions() + ",\"missed\":" + row.getMissedSessions()
                            + ",\"percentage\":" + row.getAttendancePercentage() + "}");
                }
                out.print("],\"trend\":[");
                for (int i = 0; i < trend.size(); i++) {
                    DailyAttendance daily = trend.get(i);
                    if (i > 0) out.print(",");
                    out.print("{\"date\":\"" + json(daily.getDate()) + "\",\"sessions\":" + daily.getSessions()
                            + ",\"present\":" + daily.getPresent() + "}");
                }
                out.print("]}");
            }
        } catch (Exception exception) {
            throw new IOException("Unable to load attendance analytics", exception);
        }
    }

    private boolean canAccessClassroom(User user, long classroomId) throws Exception {
        return containsClassroom(dao.findClassrooms(user.getUserId(), "ADMIN".equals(user.getRole())), classroomId);
    }

    private boolean containsClassroom(List<Classroom> classrooms, long classroomId) {
        for (Classroom classroom : classrooms) {
            if (classroom.getClassroomId() == classroomId) return true;
        }
        return false;
    }

    private int parseMonth(String value, int fallback) {
        try {
            int month = Integer.parseInt(value);
            return month >= 1 && month <= 12 ? month : fallback;
        } catch (Exception exception) {
            return fallback;
        }
    }

    private int parseYear(String value, int fallback) {
        try {
            int year = Integer.parseInt(value);
            return year >= 2000 && year <= 2200 ? year : fallback;
        } catch (Exception exception) {
            return fallback;
        }
    }

    private Long parseLong(String value) {
        try { return value == null || value.isBlank() ? null : Long.valueOf(value); }
        catch (NumberFormatException exception) { return null; }
    }

    private String csv(String value) {
        String text = value == null ? "" : value;
        String leadingTrimmed = text.stripLeading();
        if (!leadingTrimmed.isEmpty() && "=+-@".indexOf(leadingTrimmed.charAt(0)) >= 0) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private String json(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\b", "\\b")
                .replace("\f", "\\f").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
