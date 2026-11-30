package com.attendance.servlet;

import com.attendance.dao.AttendanceDAO;
import com.attendance.dao.SessionDAO;
import com.attendance.model.AttendanceRecord;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

@WebServlet("/reports")
public class ReportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String roll = req.getParameter("roll");
        String className = req.getParameter("className");
        LocalDate start = parseDate(req.getParameter("startDate"));
        LocalDate end = parseDate(req.getParameter("endDate"));
        Long sessionId = parseLong(req.getParameter("sessionId"));
        try {
            AttendanceDAO dao = new AttendanceDAO();
            List<AttendanceRecord> records = dao.findFiltered(roll, start, end, className, sessionId);
            req.setAttribute("records", records);
            req.setAttribute("sessions", new SessionDAO().findAll());
            req.setAttribute("totalPresent", records.size());
            req.getRequestDispatcher("/jsp/reports.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException(exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("text/csv");
        res.setHeader("Content-Disposition", "attachment; filename=\"attendance-report.csv\"");
        try (PrintWriter out = res.getWriter()) {
            out.println("Roll Number,Student Name,Class,Session,Date,Time,Scan Method");
            AttendanceDAO dao = new AttendanceDAO();
            List<AttendanceRecord> records = dao.findFiltered(
                    req.getParameter("roll"), parseDate(req.getParameter("startDate")),
                    parseDate(req.getParameter("endDate")), req.getParameter("className"),
                    parseLong(req.getParameter("sessionId")));
            for (AttendanceRecord record : records) {
                out.printf("%s,%s,%s,%s,%s,%s,%s%n",
                        csv(record.getRollNumber()), csv(record.getStudentName()), csv(record.getClassName()),
                        csv(record.getSessionName()), record.getAttendanceDate(), record.getAttendanceTime(),
                        record.getScanMethod());
            }
        } catch (Exception exception) {
            throw new IOException("Unable to export report", exception);
        }
    }

    private LocalDate parseDate(String value) {
        try { return value == null || value.isBlank() ? null : LocalDate.parse(value); }
        catch (Exception exception) { return null; }
    }

    private Long parseLong(String value) {
        try { return value == null || value.isBlank() ? null : Long.valueOf(value); }
        catch (Exception exception) { return null; }
    }

    private String csv(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }
}
