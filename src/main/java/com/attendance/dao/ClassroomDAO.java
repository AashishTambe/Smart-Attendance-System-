package com.attendance.dao;

import com.attendance.model.Classroom;
import com.attendance.model.ClassroomEnrollment;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.security.SecureRandom;

public class ClassroomDAO {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public long create(Classroom classroom) throws SQLException {
        String sql = "INSERT INTO classrooms(classroom_name,subject_name,class_name,join_code,faculty_id,status)"
                + " VALUES(?,?,?,?,?,'ACTIVE')";
        String checkSql = "SELECT 1 FROM classrooms WHERE join_code=?";
        SQLException lastFailure = null;
        for (int attempt = 0; attempt < 10; attempt++) {
            classroom.setJoinCode(generateJoinCode());
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement check = con.prepareStatement(checkSql)) {
                check.setString(1, classroom.getJoinCode());
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) continue;
                }
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, classroom.getClassroomName());
                    ps.setString(2, classroom.getSubjectName());
                    ps.setString(3, classroom.getClassName());
                    ps.setString(4, classroom.getJoinCode());
                    ps.setLong(5, classroom.getFacultyId());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) return keys.getLong(1);
                    }
                    throw new SQLException("Classroom was created without a generated ID");
                }
            } catch (SQLIntegrityConstraintViolationException exception) {
                lastFailure = exception;
            }
        }
        throw new SQLException("Unable to generate a unique classroom join code after 10 attempts", lastFailure);
    }

    public List<Classroom> findByFaculty(long facultyId) throws SQLException {
        String sql = "SELECT c.*,COUNT(e.enrollment_id) enrolled_count FROM classrooms c"
                + " LEFT JOIN classroom_enrollments e ON e.classroom_id=c.classroom_id"
                + " WHERE c.faculty_id=? AND c.status='ACTIVE' GROUP BY c.classroom_id ORDER BY c.created_at DESC";
        List<Classroom> classrooms = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, facultyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) classrooms.add(mapClassroom(rs));
            }
        }
        return classrooms;
    }

    public Classroom findById(long classroomId) throws SQLException {
        String sql = "SELECT c.*,COUNT(e.enrollment_id) enrolled_count FROM classrooms c"
                + " LEFT JOIN classroom_enrollments e ON e.classroom_id=c.classroom_id"
                + " WHERE c.classroom_id=? GROUP BY c.classroom_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, classroomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapClassroom(rs) : null;
            }
        }
    }

    public Classroom findActiveByJoinCode(String joinCode) throws SQLException {
        String sql = "SELECT c.*,COUNT(e.enrollment_id) enrolled_count FROM classrooms c"
                + " LEFT JOIN classroom_enrollments e ON e.classroom_id=c.classroom_id"
                + " WHERE c.join_code=? AND c.status='ACTIVE' GROUP BY c.classroom_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, joinCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapClassroom(rs) : null;
            }
        }
    }

    public List<ClassroomEnrollment> findRoster(long classroomId) throws SQLException {
        String sql = "SELECT e.enrollment_id,e.classroom_id,e.student_id,e.joined_at,"
                + "s.roll_number,s.full_name FROM classroom_enrollments e"
                + " JOIN students s ON s.student_id=e.student_id"
                + " WHERE e.classroom_id=? ORDER BY s.roll_number";
        List<ClassroomEnrollment> roster = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, classroomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClassroomEnrollment enrollment = new ClassroomEnrollment();
                    enrollment.setEnrollmentId(rs.getLong("enrollment_id"));
                    enrollment.setClassroomId(rs.getLong("classroom_id"));
                    enrollment.setStudentId(rs.getLong("student_id"));
                    enrollment.setRollNumber(rs.getString("roll_number"));
                    enrollment.setStudentName(rs.getString("full_name"));
                    Timestamp joinedAt = rs.getTimestamp("joined_at");
                    if (joinedAt != null) enrollment.setJoinedAt(joinedAt.toLocalDateTime());
                    roster.add(enrollment);
                }
            }
        }
        return roster;
    }

    public boolean enrollStudent(String joinCode, long studentId) throws SQLException {
        String sql = "INSERT INTO classroom_enrollments(classroom_id,student_id)"
                + " SELECT c.classroom_id,? FROM classrooms c"
                + " JOIN students s ON s.student_id=? AND s.status='ACTIVE'"
                + " WHERE c.join_code=? AND c.status='ACTIVE'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, studentId);
            ps.setLong(2, studentId);
            ps.setString(3, joinCode);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean isEnrolled(long classroomId, long studentId) throws SQLException {
        String sql = "SELECT 1 FROM classroom_enrollments WHERE classroom_id=? AND student_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, classroomId);
            ps.setLong(2, studentId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private String generateJoinCode() {
        StringBuilder code = new StringBuilder(6);
        for (int i = 0; i < 6; i++) code.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        return code.toString();
    }

    private Classroom mapClassroom(ResultSet rs) throws SQLException {
        Classroom classroom = new Classroom();
        classroom.setClassroomId(rs.getLong("classroom_id"));
        classroom.setClassroomName(rs.getString("classroom_name"));
        classroom.setSubjectName(rs.getString("subject_name"));
        classroom.setClassName(rs.getString("class_name"));
        classroom.setJoinCode(rs.getString("join_code"));
        classroom.setFacultyId(rs.getLong("faculty_id"));
        classroom.setStatus(rs.getString("status"));
        classroom.setEnrolledStudentCount(rs.getInt("enrolled_count"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) classroom.setCreatedAt(created.toLocalDateTime());
        return classroom;
    }
}
