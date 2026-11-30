package com.attendance.servlet;

import com.attendance.dao.AttendanceDAO;
import com.attendance.dao.SessionDAO;
import com.attendance.dao.StudentDAO;
import com.attendance.model.AttendanceRecord;
import com.attendance.model.AttendanceSession;
import com.attendance.model.Student;
import com.attendance.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@WebServlet("/attendance/scan")
public class AttendanceServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        PrintWriter out = res.getWriter();
        String rollNumber = req.getParameter("roll_number");
        String scanMethod = req.getParameter("scan_method");
        String sessionValue = req.getParameter("session_id");
        try {
            if (rollNumber == null || rollNumber.trim().isEmpty()) {
                write(out, "error", "Unregistered Roll Number", null);
                return;
            }
            long sessionId = Long.parseLong(sessionValue);
            AttendanceSession session = new SessionDAO().findById(sessionId);
            if (session == null) {
                write(out, "error", "Attendance session not found", null);
                return;
            }
            if (!"OPEN".equals(session.getStatus())) {
                write(out, "error", "Attendance session is closed", null);
                return;
            }
            User user = (User) req.getSession().getAttribute("loggedUser");
            if (!"ADMIN".equals(user.getRole()) && session.getCreatedBy() != user.getUserId()) {
                write(out, "error", "You cannot scan attendance for this session", null);
                return;
            }
            Student student = new StudentDAO().findByRollNumber(rollNumber.trim());
            if (student == null) {
                write(out, "error", "Unregistered Roll Number", null);
                return;
            }
            if (!"ACTIVE".equals(student.getStatus())) {
                write(out, "error", "Student account is inactive", null);
                return;
            }
            if (!student.getClassName().equalsIgnoreCase(session.getClassName())) {
                write(out, "error", "Class mismatch", null);
                return;
            }
            AttendanceDAO dao = new AttendanceDAO();
            if (dao.alreadyRecorded(sessionId, student.getStudentId())) {
                write(out, "warning", "Attendance already recorded for this session", student);
                return;
            }
            AttendanceRecord record = new AttendanceRecord();
            record.setSessionId(sessionId);
            record.setStudentId(student.getStudentId());
            record.setRollNumber(student.getRollNumber());
            record.setAttendanceDate(LocalDate.now());
            record.setAttendanceTime(LocalTime.now().withNano(0));
            record.setRecordedBy(user.getUserId());
            record.setScanMethod("WEBCAM".equalsIgnoreCase(scanMethod) ? "WEBCAM" : "USB_SCANNER");
            if (dao.insert(record)) {
                write(out, "success", "Marked Present", student);
            } else {
                write(out, "error", "Unable to record attendance", null);
            }
        } catch (Exception exception) {
            write(out, "error", "Invalid scan request", null);
        }
    }

    private void write(PrintWriter out, String status, String message, Student student) {
        LocalTime time = LocalTime.now().withNano(0);
        String safeMessage = escape(message);
        if (student == null) {
            out.printf("{\"status\":\"%s\",\"message\":\"%s\",\"timestamp\":\"%s\"}",
                    status, safeMessage, time.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            return;
        }
        out.printf("{\"status\":\"%s\",\"message\":\"%s\",\"timestamp\":\"%s\","
                        + "\"student\":{\"rollNumber\":\"%s\",\"fullName\":\"%s\",\"className\":\"%s\"}}",
                status, safeMessage, time.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                escape(student.getRollNumber()), escape(student.getFullName()), escape(student.getClassName()));
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
