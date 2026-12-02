package com.attendance.dao;

import com.attendance.model.AttendanceSession;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SessionDAO {
    public long create(AttendanceSession session) throws SQLException {
        String sql = "INSERT INTO attendance_sessions(session_name,subject_name,class_name,session_date,created_by,classroom_id,status) VALUES(?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, session.getSessionName());
            ps.setString(2, session.getSubjectName());
            ps.setString(3, session.getClassName());
            ps.setDate(4, Date.valueOf(session.getSessionDate()));
            ps.setLong(5, session.getCreatedBy());
            if (session.getClassroomId() == null) ps.setNull(6, Types.BIGINT);
            else ps.setLong(6, session.getClassroomId());
            ps.setString(7, "OPEN");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        return 0;
    }

    public AttendanceSession findById(long sessionId) throws SQLException {
        String sql = "SELECT s.*,u.full_name creator_name FROM attendance_sessions s JOIN users u ON u.user_id=s.created_by WHERE s.session_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSession(rs) : null;
            }
        }
    }

    public List<AttendanceSession> findByCreator(long userId) throws SQLException {
        return find("s.created_by=?", userId);
    }

    public List<AttendanceSession> findAll() throws SQLException {
        return find("1=1", null);
    }

    private List<AttendanceSession> find(String whereClause, Long value) throws SQLException {
        List<AttendanceSession> sessions = new ArrayList<>();
        String sql = "SELECT s.*,u.full_name creator_name FROM attendance_sessions s JOIN users u ON u.user_id=s.created_by"
                + " WHERE " + whereClause + " ORDER BY s.session_date DESC,s.session_id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (value != null) ps.setLong(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) sessions.add(mapSession(rs));
            }
        }
        return sessions;
    }

    public boolean close(long sessionId) throws SQLException {
        String sql = "UPDATE attendance_sessions SET status='CLOSED' WHERE session_id=? AND status='OPEN'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            return ps.executeUpdate() == 1;
        }
    }

    public int totalToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM attendance_sessions WHERE session_date=CURDATE()";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next(); return rs.getInt(1);
        }
    }

    private AttendanceSession mapSession(ResultSet rs) throws SQLException {
        AttendanceSession session = new AttendanceSession();
        session.setSessionId(rs.getLong("session_id"));
        session.setSessionName(rs.getString("session_name"));
        session.setSubjectName(rs.getString("subject_name"));
        session.setClassName(rs.getString("class_name"));
        session.setSessionDate(rs.getDate("session_date").toLocalDate());
        session.setCreatedBy(rs.getLong("created_by"));
        long classroomId = rs.getLong("classroom_id");
        session.setClassroomId(rs.wasNull() ? null : classroomId);
        session.setCreatorName(rs.getString("creator_name"));
        session.setStatus(rs.getString("status"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) session.setCreatedAt(created.toLocalDateTime());
        return session;
    }
}
