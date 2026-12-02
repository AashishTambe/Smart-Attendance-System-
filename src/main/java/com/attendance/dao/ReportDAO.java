package com.attendance.dao;

import com.attendance.model.AttendanceSummary;
import com.attendance.model.ClassTeacherRow;
import com.attendance.model.Classroom;
import com.attendance.model.DailyAttendance;
import com.attendance.model.Student;
import com.attendance.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {
    public List<Classroom> findClassrooms(long userId, boolean administrator) throws SQLException {
        String sql = "SELECT c.*,COUNT(e.enrollment_id) enrolled_count FROM classrooms c"
                + " LEFT JOIN classroom_enrollments e ON e.classroom_id=c.classroom_id"
                + (administrator ? " WHERE c.status='ACTIVE'" : " WHERE c.status='ACTIVE' AND c.faculty_id=?")
                + " GROUP BY c.classroom_id ORDER BY c.classroom_name";
        List<Classroom> classrooms = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (!administrator) ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Classroom classroom = new Classroom();
                    classroom.setClassroomId(rs.getLong("classroom_id"));
                    classroom.setClassroomName(rs.getString("classroom_name"));
                    classroom.setSubjectName(rs.getString("subject_name"));
                    classroom.setClassName(rs.getString("class_name"));
                    classroom.setJoinCode(rs.getString("join_code"));
                    classroom.setFacultyId(rs.getLong("faculty_id"));
                    classroom.setStatus(rs.getString("status"));
                    classroom.setEnrolledStudentCount(rs.getInt("enrolled_count"));
                    Timestamp timestamp = rs.getTimestamp("created_at");
                    if (timestamp != null) classroom.setCreatedAt(timestamp.toLocalDateTime());
                    classrooms.add(classroom);
                }
            }
        }
        return classrooms;
    }

    public List<AttendanceSummary> findMonthlyClassroomReport(long classroomId, int month, int year)
            throws SQLException {
        String sql = "SELECT st.student_id,st.roll_number,st.full_name,COUNT(s.session_id) total_sessions,"
                + " SUM(CASE WHEN r.attendance_id IS NOT NULL THEN 1 ELSE 0 END) attended"
                + " FROM classroom_enrollments e JOIN students st ON st.student_id=e.student_id"
                + " LEFT JOIN attendance_sessions s ON s.classroom_id=e.classroom_id AND s.status='CLOSED'"
                + " AND MONTH(s.session_date)=? AND YEAR(s.session_date)=?"
                + " LEFT JOIN attendance_records r ON r.session_id=s.session_id AND r.student_id=st.student_id"
                + " WHERE e.classroom_id=? AND st.status='ACTIVE'"
                + " GROUP BY st.student_id,st.roll_number,st.full_name ORDER BY st.roll_number";
        List<AttendanceSummary> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, month);
            ps.setInt(2, year);
            ps.setLong(3, classroomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AttendanceSummary summary = new AttendanceSummary();
                    summary.setStudentId(rs.getLong("student_id"));
                    summary.setRollNumber(rs.getString("roll_number"));
                    summary.setStudentName(rs.getString("full_name"));
                    summary.setTotalSessions(rs.getInt("total_sessions"));
                    summary.setAttendedSessions(rs.getInt("attended"));
                    summary.setMissedSessions(summary.getTotalSessions() - summary.getAttendedSessions());
                    summary.setAttendancePercentage(percent(summary.getAttendedSessions(), summary.getTotalSessions()));
                    result.add(summary);
                }
            }
        }
        return result;
    }

    public List<DailyAttendance> findDailyTrend(long classroomId, int month, int year) throws SQLException {
        String sql = "SELECT DATE_FORMAT(s.session_date,'%Y-%m-%d') report_date,"
                + " COUNT(DISTINCT s.session_id) sessions,COUNT(r.attendance_id) present"
                + " FROM attendance_sessions s LEFT JOIN attendance_records r ON r.session_id=s.session_id"
                + " WHERE s.classroom_id=? AND s.status='CLOSED' AND MONTH(s.session_date)=? AND YEAR(s.session_date)=?"
                + " GROUP BY s.session_date ORDER BY s.session_date";
        List<DailyAttendance> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, classroomId);
            ps.setInt(2, month);
            ps.setInt(3, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DailyAttendance daily = new DailyAttendance();
                    daily.setDate(rs.getString("report_date"));
                    daily.setSessions(rs.getInt("sessions"));
                    daily.setPresent(rs.getInt("present"));
                    result.add(daily);
                }
            }
        }
        return result;
    }

    public List<Student> findActiveStudentsByClass(String className, String search) throws SQLException {
        String sql = "SELECT * FROM students WHERE status='ACTIVE' AND class_name=?"
                + " AND (?='' OR roll_number LIKE ? OR full_name LIKE ?) ORDER BY roll_number";
        List<Student> students = new ArrayList<>();
        String term = search == null ? "" : search.trim();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, className);
            ps.setString(2, term);
            ps.setString(3, "%" + term + "%");
            ps.setString(4, "%" + term + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Student student = new Student();
                    student.setStudentId(rs.getLong("student_id"));
                    student.setRollNumber(rs.getString("roll_number"));
                    student.setFullName(rs.getString("full_name"));
                    student.setClassName(rs.getString("class_name"));
                    student.setDepartment(rs.getString("department"));
                    student.setEmail(rs.getString("email"));
                    student.setStatus(rs.getString("status"));
                    students.add(student);
                }
            }
        }
        return students;
    }

    public List<Classroom> findClassroomsForClass(String className) throws SQLException {
        String sql = "SELECT DISTINCT c.classroom_id,c.classroom_name,c.subject_name,c.class_name,"
                + " c.join_code,c.faculty_id,c.status,c.created_at,0 enrolled_count"
                + " FROM classrooms c JOIN classroom_enrollments e ON e.classroom_id=c.classroom_id"
                + " JOIN students st ON st.student_id=e.student_id"
                + " WHERE st.class_name=? AND st.status='ACTIVE' AND c.status='ACTIVE'"
                + " ORDER BY c.subject_name,c.classroom_name";
        List<Classroom> classrooms = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, className);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Classroom classroom = new Classroom();
                    classroom.setClassroomId(rs.getLong("classroom_id"));
                    classroom.setClassroomName(rs.getString("classroom_name"));
                    classroom.setSubjectName(rs.getString("subject_name"));
                    classroom.setClassName(rs.getString("class_name"));
                    classroom.setJoinCode(rs.getString("join_code"));
                    classroom.setFacultyId(rs.getLong("faculty_id"));
                    classroom.setStatus(rs.getString("status"));
                    classrooms.add(classroom);
                }
            }
        }
        return classrooms;
    }

    public List<AttendanceSummary> findStudentClassroomMatrix(String className, int month, int year,
                                                               Long classroomId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT st.student_id,st.roll_number,st.full_name,"
                + " c.classroom_id,c.classroom_name,c.subject_name,COUNT(s.session_id) total_sessions,"
                + " SUM(CASE WHEN r.attendance_id IS NOT NULL THEN 1 ELSE 0 END) attended"
                + " FROM students st JOIN classroom_enrollments e ON e.student_id=st.student_id"
                + " JOIN classrooms c ON c.classroom_id=e.classroom_id"
                + " LEFT JOIN attendance_sessions s ON s.classroom_id=c.classroom_id AND s.status='CLOSED'"
                + " AND MONTH(s.session_date)=? AND YEAR(s.session_date)=?"
                + " LEFT JOIN attendance_records r ON r.session_id=s.session_id AND r.student_id=st.student_id"
                + " WHERE st.status='ACTIVE' AND st.class_name=? AND c.status='ACTIVE'");
        if (classroomId != null) sql.append(" AND c.classroom_id=?");
        sql.append(" GROUP BY st.student_id,st.roll_number,st.full_name,c.classroom_id,c.classroom_name,c.subject_name");
        sql.append(" ORDER BY st.roll_number,c.subject_name,c.classroom_name");
        List<AttendanceSummary> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            ps.setInt(1, month);
            ps.setInt(2, year);
            ps.setString(3, className);
            if (classroomId != null) ps.setLong(4, classroomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AttendanceSummary summary = new AttendanceSummary();
                    summary.setClassroomId(rs.getLong("classroom_id"));
                    summary.setClassroomName(rs.getString("classroom_name"));
                    summary.setSubjectName(rs.getString("subject_name"));
                    summary.setTotalSessions(rs.getInt("total_sessions"));
                    summary.setAttendedSessions(rs.getInt("attended"));
                    summary.setMissedSessions(summary.getTotalSessions() - summary.getAttendedSessions());
                    summary.setAttendancePercentage(percent(summary.getAttendedSessions(), summary.getTotalSessions()));
                    summary.setStudentId(rs.getLong("student_id"));
                    summary.setRollNumber(rs.getString("roll_number"));
                    summary.setStudentName(rs.getString("full_name"));
                    result.add(summary);
                }
            }
        }
        return result;
    }

    private double percent(int attended, int total) {
        return total == 0 ? 0 : Math.round(attended * 10000.0 / total) / 100.0;
    }
}
