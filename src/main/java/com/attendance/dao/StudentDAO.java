package com.attendance.dao;

import com.attendance.model.Student;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentDAO {
    public enum RegistrationResult {
        REGISTERED,
        EMAIL_ALREADY_REGISTERED,
        ROLL_NUMBER_ALREADY_REGISTERED
    }

    public List<Student> findAll() throws SQLException {
        return findBySearch("");
    }

    public List<Student> findBySearch(String search) throws SQLException {
        String sql = "SELECT * FROM students WHERE (roll_number LIKE ? OR full_name LIKE ? OR class_name LIKE ?) ORDER BY roll_number";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String term = "%" + (search == null ? "" : search.trim()) + "%";
            ps.setString(1, term);
            ps.setString(2, term);
            ps.setString(3, term);
            List<Student> students = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) students.add(mapStudent(rs));
            }
            return students;
        }
    }

    public List<String> findDistinctClassNames() throws SQLException {
        String sql = "SELECT class_name FROM students WHERE class_name IS NOT NULL AND TRIM(class_name)<>''"
                + " UNION SELECT class_name FROM classrooms WHERE class_name IS NOT NULL AND TRIM(class_name)<>''"
                + " UNION SELECT assigned_class FROM users WHERE role='CLASS_TEACHER'"
                + " AND assigned_class IS NOT NULL AND TRIM(assigned_class)<>'' ORDER BY class_name";
        List<String> classNames = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) classNames.add(rs.getString(1));
        }
        return classNames;
    }

    public Student findByRollNumber(String rollNumber) throws SQLException {
        String sql = "SELECT * FROM students WHERE roll_number=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, rollNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStudent(rs) : null;
            }
        }
    }

    public Student findByUserId(long userId) throws SQLException {
        String sql = "SELECT * FROM students WHERE user_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStudent(rs) : null;
            }
        }
    }

    public Student findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM students WHERE LOWER(email)=LOWER(?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStudent(rs) : null;
            }
        }
    }

    public boolean rollNumberExists(String rollNumber, long excludedId) throws SQLException {
        String sql = "SELECT 1 FROM students WHERE roll_number=? AND student_id<>?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, rollNumber);
            ps.setLong(2, excludedId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean create(Student student) throws SQLException {
        String sql = "INSERT INTO students(roll_number,full_name,class_name,department,email,status) VALUES(?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, student);
            return ps.executeUpdate() == 1;
        }
    }

    public RegistrationResult registerStudentAccount(String fullName, String rollNumber, String className,
                                                     String department, String email, String passwordHash)
            throws SQLException {
        String insertUser = "INSERT INTO users(full_name,email,password_hash,role,status,auth_provider)"
                + " VALUES(?,?,?,'STUDENT','ACTIVE','LOCAL')";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (exists(con, "SELECT 1 FROM users WHERE email=? FOR UPDATE", email)) {
                    con.rollback();
                    return RegistrationResult.EMAIL_ALREADY_REGISTERED;
                }

                long existingStudentId = 0;
                boolean hasUnlinkedStudent = false;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT student_id,user_id FROM students WHERE roll_number=? FOR UPDATE")) {
                    ps.setString(1, rollNumber);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            if (rs.getObject("user_id") != null) {
                                con.rollback();
                                return RegistrationResult.ROLL_NUMBER_ALREADY_REGISTERED;
                            }
                            existingStudentId = rs.getLong("student_id");
                            hasUnlinkedStudent = true;
                        }
                    }
                }

                long userId;
                try (PreparedStatement ps = con.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, fullName);
                    ps.setString(2, email);
                    ps.setString(3, passwordHash);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Unable to create student user account");
                        userId = keys.getLong(1);
                    }
                }

                if (hasUnlinkedStudent) {
                    String updateStudent = "UPDATE students SET user_id=?,full_name=?,class_name=?,department=?,"
                            + "email=?,status='ACTIVE' WHERE student_id=? AND user_id IS NULL";
                    try (PreparedStatement ps = con.prepareStatement(updateStudent)) {
                        ps.setLong(1, userId);
                        ps.setString(2, fullName);
                        ps.setString(3, className);
                        ps.setString(4, department);
                        ps.setString(5, email);
                        ps.setLong(6, existingStudentId);
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Unable to link the new user to the student record");
                        }
                    }
                } else {
                    String insertStudent = "INSERT INTO students(user_id,roll_number,full_name,class_name,"
                            + "department,email,status) VALUES(?,?,?,?,?,?,'ACTIVE')";
                    try (PreparedStatement ps = con.prepareStatement(insertStudent)) {
                        ps.setLong(1, userId);
                        ps.setString(2, rollNumber);
                        ps.setString(3, fullName);
                        ps.setString(4, className);
                        ps.setString(5, department);
                        ps.setString(6, email);
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Unable to create student record");
                        }
                    }
                }

                con.commit();
                return RegistrationResult.REGISTERED;
            } catch (SQLException exception) {
                boolean rolledBack = rollback(con, exception);
                if (rolledBack && isDuplicateKeyViolation(exception)) {
                    if (exists(con, "SELECT 1 FROM users WHERE email=?", email)) {
                        return RegistrationResult.EMAIL_ALREADY_REGISTERED;
                    }
                    if (exists(con, "SELECT 1 FROM students WHERE roll_number=? AND user_id IS NOT NULL",
                            rollNumber)) {
                        return RegistrationResult.ROLL_NUMBER_ALREADY_REGISTERED;
                    }
                }
                throw exception;
            } catch (RuntimeException exception) {
                rollback(con, exception);
                throw exception;
            }
        }
    }

    private boolean exists(Connection con, String sql, String value) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean rollback(Connection con, Exception originalException) {
        try {
            con.rollback();
            return true;
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
            return false;
        }
    }

    private boolean isDuplicateKeyViolation(SQLException exception) {
        if (exception.getErrorCode() == 1062) return true;
        String message = exception.getMessage();
        return "23000".equals(exception.getSQLState()) && message != null
                && message.toLowerCase(Locale.ROOT).contains("duplicate");
    }

    public boolean update(Student student) throws SQLException {
        String sql = "UPDATE students SET roll_number=?,full_name=?,class_name=?,department=?,email=?,status=? WHERE student_id=?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    bind(ps, student);
                    ps.setLong(7, student.getStudentId());
                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }
                Long linkedUserId = null;
                try (PreparedStatement ps = con.prepareStatement("SELECT user_id FROM students WHERE student_id=?")) {
                    ps.setLong(1, student.getStudentId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            long value = rs.getLong("user_id");
                            if (!rs.wasNull()) linkedUserId = value;
                        }
                    }
                }
                if (linkedUserId != null) {
                    if (student.getEmail() == null || student.getEmail().isBlank()) {
                        throw new SQLException("Email is required for a student with a login account");
                    }
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE users SET full_name=?,email=?,status=? WHERE user_id=?")) {
                        ps.setString(1, student.getFullName().trim());
                        ps.setString(2, student.getEmail().trim().toLowerCase(Locale.ROOT));
                        ps.setString(3, student.getStatus());
                        ps.setLong(4, linkedUserId);
                        if (ps.executeUpdate() != 1) throw new SQLException("Unable to synchronize student account");
                    }
                }
                con.commit();
                return true;
            } catch (SQLException exception) {
                con.rollback();
                throw exception;
            }
        }
    }

    public boolean setStatus(long studentId, String status) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Long linkedUserId = null;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT user_id FROM students WHERE student_id=? FOR UPDATE")) {
                    ps.setLong(1, studentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                        long value = rs.getLong("user_id");
                        if (!rs.wasNull()) linkedUserId = value;
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE students SET status=? WHERE student_id=?")) {
                    ps.setString(1, status);
                    ps.setLong(2, studentId);
                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                if (linkedUserId != null) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE users SET status=? WHERE user_id=? AND role='STUDENT'")) {
                        ps.setString(1, status);
                        ps.setLong(2, linkedUserId);
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Unable to synchronize student account status");
                        }
                    }
                }
                con.commit();
                return true;
            } catch (SQLException exception) {
                rollback(con, exception);
                throw exception;
            } catch (RuntimeException exception) {
                rollback(con, exception);
                throw exception;
            }
        }
    }

    private void bind(PreparedStatement ps, Student student) throws SQLException {
        ps.setString(1, student.getRollNumber().trim());
        ps.setString(2, student.getFullName().trim());
        ps.setString(3, student.getClassName().trim());
        ps.setString(4, student.getDepartment() == null ? "" : student.getDepartment().trim());
        ps.setString(5, student.getEmail() == null || student.getEmail().trim().isEmpty() ? null : student.getEmail().trim());
        ps.setString(6, student.getStatus());
    }

    private Student mapStudent(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setStudentId(rs.getLong("student_id"));
        long userId = rs.getLong("user_id");
        student.setUserId(rs.wasNull() ? null : userId);
        student.setRollNumber(rs.getString("roll_number"));
        student.setFullName(rs.getString("full_name"));
        student.setClassName(rs.getString("class_name"));
        student.setDepartment(rs.getString("department"));
        student.setEmail(rs.getString("email"));
        student.setStatus(rs.getString("status"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) student.setCreatedAt(created.toLocalDateTime());
        return student;
    }
}
