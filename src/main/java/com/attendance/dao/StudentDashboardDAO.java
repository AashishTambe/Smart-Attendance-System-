package com.attendance.dao;

import com.attendance.model.AttendanceSummary;
import com.attendance.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

public class StudentDashboardDAO {
    public AttendanceSummary findOverallSummary(long studentId) throws SQLException {
        String sql = "SELECT COUNT(s.session_id) total_sessions,"
                + " SUM(CASE WHEN r.attendance_id IS NOT NULL THEN 1 ELSE 0 END) attended,"
                + " COUNT(DISTINCT e.classroom_id) classrooms"
                + " FROM classroom_enrollments e"
                + " LEFT JOIN attendance_sessions s ON s.classroom_id=e.classroom_id AND s.status='CLOSED'"
                + " LEFT JOIN attendance_records r ON r.session_id=s.session_id AND r.student_id=e.student_id"
                + " WHERE e.student_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                AttendanceSummary summary = new AttendanceSummary();
                summary.setTotalSessions(rs.getInt("total_sessions"));
                summary.setAttendedSessions(rs.getInt("attended"));
                summary.setMissedSessions(summary.getTotalSessions() - summary.getAttendedSessions());
                summary.setEnrolledClassrooms(rs.getInt("classrooms"));
                summary.setAttendancePercentage(percent(summary.getAttendedSessions(), summary.getTotalSessions()));
                return summary;
            }
        }
    }

    public List<AttendanceSummary> findClassroomSummaries(long studentId) throws SQLException {
        String sql = "SELECT c.classroom_id,c.classroom_name,c.subject_name,"
                + " COUNT(s.session_id) total_sessions,"
                + " SUM(CASE WHEN r.attendance_id IS NOT NULL THEN 1 ELSE 0 END) attended"
                + " FROM classroom_enrollments e JOIN classrooms c ON c.classroom_id=e.classroom_id"
                + " LEFT JOIN attendance_sessions s ON s.classroom_id=c.classroom_id AND s.status='CLOSED'"
                + " LEFT JOIN attendance_records r ON r.session_id=s.session_id AND r.student_id=e.student_id"
                + " WHERE e.student_id=? AND c.status='ACTIVE'"
                + " GROUP BY c.classroom_id,c.classroom_name,c.subject_name ORDER BY c.classroom_name";
        List<AttendanceSummary> summaries = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, studentId);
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
                    summaries.add(summary);
                }
            }
        }
        return summaries;
    }

    public List<AttendanceSummary> findHistory(long studentId, Long classroomId, Integer month) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT c.classroom_id,c.classroom_name,c.subject_name,"
                + " s.session_name,s.session_date,COALESCE(MIN(r.attendance_time),TIME(s.created_at)) attendance_time,"
                + " CASE WHEN r.attendance_id IS NULL THEN 'ABSENT' ELSE 'PRESENT' END attendance_status"
                + " FROM classroom_enrollments e JOIN classrooms c ON c.classroom_id=e.classroom_id"
                + " JOIN attendance_sessions s ON s.classroom_id=c.classroom_id AND s.status='CLOSED'"
                + " LEFT JOIN attendance_records r ON r.session_id=s.session_id AND r.student_id=e.student_id"
                + " WHERE e.student_id=?");
        if (classroomId != null) sql.append(" AND c.classroom_id=?");
        if (month != null) sql.append(" AND MONTH(s.session_date)=?");
        sql.append(" GROUP BY c.classroom_id,c.classroom_name,c.subject_name,s.session_id,s.session_name,s.session_date,r.attendance_id");
        sql.append(" ORDER BY s.session_date DESC,s.session_id DESC");
        List<AttendanceSummary> history = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int index = 1;
            ps.setLong(index++, studentId);
            if (classroomId != null) ps.setLong(index++, classroomId);
            if (month != null) ps.setInt(index, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AttendanceSummary row = new AttendanceSummary();
                    row.setClassroomId(rs.getLong("classroom_id"));
                    row.setClassroomName(rs.getString("classroom_name"));
                    row.setSubjectName(rs.getString("subject_name"));
                    row.setSessionName(rs.getString("session_name"));
                    Date date = rs.getDate("session_date");
                    if (date != null) row.setSessionDate(date.toLocalDate());
                    Time time = rs.getTime("attendance_time");
                    if (time != null) row.setSessionTime(time.toLocalTime());
                    row.setStatus(rs.getString("attendance_status"));
                    history.add(row);
                }
            }
        }
        return history;
    }

    private double percent(int attended, int total) {
        return total == 0 ? 0 : Math.round(attended * 10000.0 / total) / 100.0;
    }
}
