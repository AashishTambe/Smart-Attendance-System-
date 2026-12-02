package com.attendance.dao;

import com.attendance.model.AttendanceRecord;
import com.attendance.model.AttendanceSession;
import com.attendance.model.Student;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AttendanceDAO {
    public enum InsertResult {
        INSERTED,
        DUPLICATE,
        NOT_INSERTED
    }

    public boolean alreadyRecorded(long sessionId, long studentId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return alreadyRecorded(con, sessionId, studentId);
        }
    }

    public InsertResult insert(AttendanceRecord record) throws SQLException {
        String sql = "INSERT INTO attendance_records(session_id,student_id,roll_number,attendance_date,"
                + "attendance_time,recorded_by,scan_method) VALUES(?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (alreadyRecorded(con, record.getSessionId(), record.getStudentId())) {
                return InsertResult.DUPLICATE;
            }
            ps.setLong(1, record.getSessionId());
            ps.setLong(2, record.getStudentId());
            ps.setString(3, record.getRollNumber());
            ps.setDate(4, Date.valueOf(record.getAttendanceDate()));
            ps.setTime(5, Time.valueOf(record.getAttendanceTime()));
            ps.setLong(6, record.getRecordedBy());
            ps.setString(7, record.getScanMethod());
            return ps.executeUpdate() == 1 ? InsertResult.INSERTED : InsertResult.NOT_INSERTED;
        } catch (SQLIntegrityConstraintViolationException exception) {
            if (isDuplicateKeyViolation(exception)) {
                return InsertResult.DUPLICATE;
            }
            throw exception;
        }
    }

    private boolean alreadyRecorded(Connection con, long sessionId, long studentId) throws SQLException {
        String sql = "SELECT 1 FROM attendance_records WHERE session_id=? AND student_id=?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setLong(2, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean isDuplicateKeyViolation(SQLIntegrityConstraintViolationException exception) {
        if (exception.getErrorCode() == 1062) {
            return true;
        }
        String message = exception.getMessage();
        return "23000".equals(exception.getSQLState()) && message != null
                && message.toLowerCase(Locale.ROOT).contains("duplicate");
    }

    public List<AttendanceRecord> findBySession(long sessionId) throws SQLException {
        String sql = "SELECT r.*,s.full_name student_name,s.class_name,ss.session_name "
                + "FROM attendance_records r JOIN students s ON s.student_id=r.student_id "
                + "JOIN attendance_sessions ss ON ss.session_id=r.session_id "
                + "WHERE r.session_id=? ORDER BY r.attendance_time DESC";
        return query(sql, List.of(sessionId));
    }

    public List<AttendanceRecord> findFiltered(String roll, LocalDate startDate, LocalDate endDate,
                                               String className, Long sessionId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT r.*,st.full_name student_name,st.class_name,ss.session_name "
                + "FROM attendance_records r JOIN students st ON st.student_id=r.student_id "
                + "JOIN attendance_sessions ss ON ss.session_id=r.session_id WHERE 1=1");
        List<Object> values = new ArrayList<>();
        if (roll != null && !roll.isBlank()) {
            sql.append(" AND (r.roll_number LIKE ? OR st.full_name LIKE ?)");
            values.add("%" + roll.trim() + "%");
            values.add("%" + roll.trim() + "%");
        }
        if (startDate != null) {
            sql.append(" AND r.attendance_date>=?");
            values.add(Date.valueOf(startDate));
        }
        if (endDate != null) {
            sql.append(" AND r.attendance_date<=?");
            values.add(Date.valueOf(endDate));
        }
        if (className != null && !className.isBlank()) {
            sql.append(" AND st.class_name=?");
            values.add(className.trim());
        }
        if (sessionId != null) {
            sql.append(" AND r.session_id=?");
            values.add(sessionId);
        }
        sql.append(" ORDER BY r.attendance_date DESC,r.attendance_time DESC");
        return query(sql.toString(), values);
    }

    public int countToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM attendance_records WHERE attendance_date=CURDATE()";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next(); return rs.getInt(1);
        }
    }

    public int countActiveStudents() throws SQLException {
        return count("SELECT COUNT(*) FROM students WHERE status='ACTIVE'");
    }

    public int countFaculty() throws SQLException {
        return count("SELECT COUNT(*) FROM users WHERE role='FACULTY' AND status='ACTIVE'");
    }

    private int count(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next(); return rs.getInt(1);
        }
    }

    private List<AttendanceRecord> query(String sql, List<?> values) throws SQLException {
        List<AttendanceRecord> records = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) ps.setObject(i + 1, values.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) records.add(mapRecord(rs));
            }
        }
        return records;
    }

    private AttendanceRecord mapRecord(ResultSet rs) throws SQLException {
        AttendanceRecord record = new AttendanceRecord();
        record.setAttendanceId(rs.getLong("attendance_id"));
        record.setSessionId(rs.getLong("session_id"));
        record.setStudentId(rs.getLong("student_id"));
        record.setRollNumber(rs.getString("roll_number"));
        record.setStudentName(rs.getString("student_name"));
        record.setClassName(rs.getString("class_name"));
        record.setSessionName(rs.getString("session_name"));
        record.setAttendanceDate(rs.getDate("attendance_date").toLocalDate());
        record.setAttendanceTime(rs.getTime("attendance_time").toLocalTime());
        record.setRecordedBy(rs.getLong("recorded_by"));
        record.setScanMethod(rs.getString("scan_method"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) record.setCreatedAt(created.toLocalDateTime());
        return record;
    }
}
