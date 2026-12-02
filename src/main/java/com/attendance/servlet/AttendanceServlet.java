package com.attendance.servlet;

import com.attendance.dao.AttendanceDAO;
import com.attendance.dao.ClassroomDAO;
import com.attendance.dao.SessionDAO;
import com.attendance.dao.StudentDAO;
import com.attendance.model.AttendanceRecord;
import com.attendance.model.AttendanceSession;
import com.attendance.model.Student;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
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
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        PrintWriter out = res.getWriter();
        String rollNumber = req.getParameter("roll_number");
        String scanMethod = req.getParameter("scan_method");
        String sessionValue = req.getParameter("session_id");
        try {
            if (rollNumber == null || rollNumber.trim().isEmpty()) {
                write(out, "ERROR", "Unregistered Roll Number", null);
                return;
            }
            if (sessionValue == null || sessionValue.isBlank()) {
                write(out, "ERROR", "Attendance session is required", null);
                return;
            }
            long sessionId = Long.parseLong(sessionValue);
            AttendanceSession session = new SessionDAO().findById(sessionId);
            if (session == null) {
                write(out, "ERROR", "Attendance session not found", null);
                return;
            }
            if (!"OPEN".equals(session.getStatus())) {
                write(out, "ERROR", "Attendance session is closed", null);
                return;
            }
            User user = (User) req.getSession().getAttribute("loggedUser");
            if (!"ADMIN".equals(user.getRole()) && session.getCreatedBy() != user.getUserId()) {
                write(out, "ERROR", "You cannot scan attendance for this session", null);
                return;
            }
            Student student = new StudentDAO().findByRollNumber(rollNumber.trim());
            if (student == null) {
                write(out, "ERROR", "Unregistered Roll Number", null);
                return;
            }
            AttendanceDAO dao = new AttendanceDAO();
            if (dao.alreadyRecorded(sessionId, student.getStudentId())) {
                write(out, "DUPLICATE", duplicateMessage(student), student);
                return;
            }
            if (!"ACTIVE".equals(student.getStatus())) {
                write(out, "ERROR", "Student account is inactive", null);
                return;
            }
            if (session.getClassroomId() != null
                    && !new ClassroomDAO().isEnrolled(session.getClassroomId(), student.getStudentId())) {
                write(out, "ERROR", "Student is not enrolled in this classroom batch", student);
                return;
            }
            if (session.getClassroomId() == null && !student.getClassName().equalsIgnoreCase(session.getClassName())) {
                write(out, "ERROR", "Class mismatch", null);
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
            AttendanceDAO.InsertResult insertResult = dao.insert(record);
            if (insertResult == AttendanceDAO.InsertResult.INSERTED) {
                write(out, "SUCCESS", "Marked Present", student);
            } else if (insertResult == AttendanceDAO.InsertResult.DUPLICATE) {
                write(out, "DUPLICATE", duplicateMessage(student), student);
            } else {
                write(out, "ERROR", "Unable to record attendance", null);
            }
        } catch (NumberFormatException exception) {
            write(out, "ERROR", "Invalid scan request", null);
        } catch (Exception exception) {
            throw new ServletException("Unable to process attendance scan", exception);
        }
    }

    private String duplicateMessage(Student student) {
        return "Attendance already recorded for " + student.getFullName()
                + " (" + student.getRollNumber() + ")";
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
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\b", "\\b")
                .replace("\f", "\\f").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
