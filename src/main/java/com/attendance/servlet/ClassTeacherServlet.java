package com.attendance.servlet;

import com.attendance.dao.ReportDAO;
import com.attendance.model.AttendanceSummary;
import com.attendance.model.ClassTeacherRow;
import com.attendance.model.Classroom;
import com.attendance.model.Student;
import com.attendance.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/class-teacher/dashboard")
public class ClassTeacherServlet extends HttpServlet {
    private final ReportDAO dao = new ReportDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loggedUser");
        String assignedClass = user.getAssignedClass();
        if (assignedClass == null || assignedClass.isBlank()) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "No class is assigned to this Class Teacher account");
            return;
        }
        try {
            int month = parseMonth(req.getParameter("month"), LocalDate.now().getMonthValue());
            int year = parseYear(req.getParameter("year"), LocalDate.now().getYear());
            Long classroomId = parseLong(req.getParameter("classroomId"));
            String search = req.getParameter("search");
            boolean defaultersOnly = "true".equals(req.getParameter("defaulters"));

            List<Classroom> classrooms = dao.findClassroomsForClass(assignedClass);
            if (classroomId != null && !containsClassroom(classrooms, classroomId)) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            List<Classroom> columns = classroomId == null ? classrooms : selectedClassroom(classrooms, classroomId);
            List<Student> students = dao.findActiveStudentsByClass(assignedClass, search);
            List<AttendanceSummary> summaries = dao.findStudentClassroomMatrix(assignedClass, month, year, classroomId);
            Map<Long, Map<Long, AttendanceSummary>> matrix = new HashMap<>();
            for (AttendanceSummary summary : summaries) {
                matrix.computeIfAbsent(summary.getStudentId(), key -> new HashMap<>())
                        .put(summary.getClassroomId(), summary);
            }

            List<ClassTeacherRow> rows = new ArrayList<>();
            for (Student student : students) {
                ClassTeacherRow row = new ClassTeacherRow();
                row.setStudent(student);
                List<AttendanceSummary> studentCells = new ArrayList<>();
                int total = 0;
                int attended = 0;
                Map<Long, AttendanceSummary> studentMatrix = matrix.getOrDefault(student.getStudentId(), Map.of());
                for (Classroom classroom : columns) {
                    AttendanceSummary cell = studentMatrix.get(classroom.getClassroomId());
                    if (cell == null) {
                        cell = new AttendanceSummary();
                        cell.setClassroomId(classroom.getClassroomId());
                        cell.setClassroomName(classroom.getClassroomName());
                        cell.setSubjectName(classroom.getSubjectName());
                        cell.setStatus("NOT_ENROLLED");
                    } else {
                        total += cell.getTotalSessions();
                        attended += cell.getAttendedSessions();
                    }
                    studentCells.add(cell);
                }
                row.setClassrooms(studentCells);
                row.setTotalSessions(total);
                row.setAttendedSessions(attended);
                row.setOverallPercentage(total == 0 ? 0 : Math.round(attended * 10000.0 / total) / 100.0);
                if (!defaultersOnly || row.getOverallPercentage() < 75) rows.add(row);
            }

            if ("csv".equalsIgnoreCase(req.getParameter("format"))) {
                writeCsv(res, columns, rows, month, year);
                return;
            }
            req.setAttribute("assignedClass", assignedClass);
            req.setAttribute("classrooms", classrooms);
            req.setAttribute("columns", columns);
            req.setAttribute("rows", rows);
            req.setAttribute("selectedClassroomId", classroomId);
            req.setAttribute("selectedMonth", month);
            req.setAttribute("selectedYear", year);
            req.setAttribute("search", search == null ? "" : search);
            req.setAttribute("defaultersOnly", defaultersOnly);
            req.setAttribute("subjectChartData", subjectChartData(columns, rows));
            req.setAttribute("studentChartData", studentChartData(rows));
            req.getRequestDispatcher("/jsp/class-teacher-dashboard.jsp").forward(req, res);
        } catch (Exception exception) {
            throw new ServletException("Unable to load Class Teacher dashboard", exception);
        }
    }

    private boolean containsClassroom(List<Classroom> classrooms, long id) {
        for (Classroom classroom : classrooms) if (classroom.getClassroomId() == id) return true;
        return false;
    }

    private List<Classroom> selectedClassroom(List<Classroom> classrooms, long id) {
        List<Classroom> result = new ArrayList<>();
        for (Classroom classroom : classrooms) if (classroom.getClassroomId() == id) result.add(classroom);
        return result;
    }

    private String subjectChartData(List<Classroom> classrooms, List<ClassTeacherRow> rows) {
        Map<String, double[]> averages = new LinkedHashMap<>();
        for (Classroom classroom : classrooms) averages.putIfAbsent(classroom.getSubjectName(), new double[2]);
        for (ClassTeacherRow row : rows) {
            for (AttendanceSummary cell : row.getClassrooms()) {
                if (!"NOT_ENROLLED".equals(cell.getStatus())) {
                    double[] totals = averages.get(cell.getSubjectName());
                    totals[0] += cell.getAttendancePercentage();
                    totals[1]++;
                }
            }
        }
        StringBuilder json = new StringBuilder("{\"labels\":[");
        int index = 0;
        for (String subject : averages.keySet()) {
            if (index++ > 0) json.append(',');
            json.append('"').append(json(subject)).append('"');
        }
        json.append("],\"values\":[");
        index = 0;
        for (double[] totals : averages.values()) {
            if (index++ > 0) json.append(',');
            json.append(totals[1] == 0 ? 0 : Math.round(totals[0] / totals[1] * 100.0) / 100.0);
        }
        return json.append("]}").toString();
    }

    private String studentChartData(List<ClassTeacherRow> rows) {
        StringBuilder json = new StringBuilder("{\"labels\":[");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) json.append(',');
            ClassTeacherRow row = rows.get(i);
            json.append('"').append(json(row.getStudent().getRollNumber() + " | " + row.getStudent().getFullName())).append('"');
        }
        json.append("],\"values\":[");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) json.append(',');
            json.append(rows.get(i).getOverallPercentage());
        }
        return json.append("]}").toString();
    }

    private String json(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\b", "\\b")
                .replace("\f", "\\f").replace("\n", "\\n").replace("\r", "\\r").replace("<", "\\u003c");
    }

    private void writeCsv(HttpServletResponse res, List<Classroom> classrooms, List<ClassTeacherRow> rows,
                          int month, int year) throws IOException {
        res.setContentType("text/csv; charset=UTF-8");
        res.setHeader("Content-Disposition", "attachment; filename=\"class-attendance-" + year + "-" + month + ".csv\"");
        try (PrintWriter out = res.getWriter()) {
            out.print("Roll Number,Student Name,Class");
            for (Classroom classroom : classrooms) out.print("," + csv(classroom.getSubjectName() + " - " + classroom.getClassroomName()));
            out.println(",Overall Attendance");
            for (ClassTeacherRow row : rows) {
                out.print(csv(row.getStudent().getRollNumber()) + "," + csv(row.getStudent().getFullName())
                        + "," + csv(row.getStudent().getClassName()));
                for (AttendanceSummary cell : row.getClassrooms()) {
                    String value = "NOT_ENROLLED".equals(cell.getStatus()) ? ""
                            : cell.getAttendedSessions() + "/" + cell.getTotalSessions() + " ("
                            + cell.getAttendancePercentage() + "%)";
                    out.print("," + csv(value));
                }
                out.printf(",%.2f%%%n", row.getOverallPercentage());
            }
        }
    }

    private String csv(String value) {
        String text = value == null ? "" : value;
        String leadingTrimmed = text.stripLeading();
        if (!leadingTrimmed.isEmpty() && "=+-@".indexOf(leadingTrimmed.charAt(0)) >= 0) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private int parseMonth(String value, int fallback) {
        try {
            int month = Integer.parseInt(value);
            return month >= 1 && month <= 12 ? month : fallback;
        } catch (Exception exception) { return fallback; }
    }

    private int parseYear(String value, int fallback) {
        try {
            int year = Integer.parseInt(value);
            return year >= 2000 && year <= 2200 ? year : fallback;
        } catch (Exception exception) { return fallback; }
    }

    private Long parseLong(String value) {
        try { return value == null || value.isBlank() ? null : Long.valueOf(value); }
        catch (NumberFormatException exception) { return null; }
    }
}
