package com.attendance.dao;

import com.attendance.model.User;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    public User authenticate(String email) throws SQLException {
        String sql = "SELECT * FROM users WHERE email=? AND status='ACTIVE'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM users WHERE email=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY full_name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(mapUser(rs));
        }
        return users;
    }

    public boolean create(User user) throws SQLException {
        String sql = "INSERT INTO users(full_name,email,password_hash,role,assigned_class,status) VALUES(?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long userId;
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, user.getFullName());
                    ps.setString(2, user.getEmail());
                    ps.setString(3, user.getPasswordHash());
                    ps.setString(4, user.getRole());
                    ps.setString(5, blankToNull(user.getAssignedClass()));
                    ps.setString(6, user.getStatus());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Unable to create user account");
                        userId = keys.getLong(1);
                    }
                }
                if ("STUDENT".equals(user.getRole())) {
                    try (PreparedStatement ps = con.prepareStatement("UPDATE students SET user_id=?"
                            + " WHERE LOWER(email)=LOWER(?) AND status='ACTIVE' AND user_id IS NULL")) {
                        ps.setLong(1, userId);
                        ps.setString(2, user.getEmail());
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("A matching unlinked active student record is required for a Student user");
                        }
                    }
                }
                con.commit();
                user.setUserId(userId);
                return true;
            } catch (SQLException exception) {
                con.rollback();
                throw exception;
            }
        }
    }

    public boolean update(User user) throws SQLException {
        String sql = "UPDATE users SET full_name=?,email=?,role=?,assigned_class=?,status=? WHERE user_id=?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String previousRole;
                try (PreparedStatement ps = con.prepareStatement("SELECT role FROM users WHERE user_id=? FOR UPDATE")) {
                    ps.setLong(1, user.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                        previousRole = rs.getString("role");
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, user.getFullName());
                    ps.setString(2, user.getEmail());
                    ps.setString(3, user.getRole());
                    ps.setString(4, blankToNull(user.getAssignedClass()));
                    ps.setString(5, user.getStatus());
                    ps.setLong(6, user.getUserId());
                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }
                if ("STUDENT".equals(previousRole) && !"STUDENT".equals(user.getRole())) {
                    try (PreparedStatement ps = con.prepareStatement("UPDATE students SET user_id=NULL WHERE user_id=?")) {
                        ps.setLong(1, user.getUserId());
                        ps.executeUpdate();
                    }
                } else if ("STUDENT".equals(user.getRole())) {
                    int linked;
                    try (PreparedStatement ps = con.prepareStatement("UPDATE students SET email=?"
                            + " WHERE user_id=? AND status='ACTIVE'")) {
                        ps.setString(1, user.getEmail());
                        ps.setLong(2, user.getUserId());
                        linked = ps.executeUpdate();
                    }
                    if (linked == 0) {
                        try (PreparedStatement ps = con.prepareStatement("UPDATE students SET user_id=?"
                                + " WHERE LOWER(email)=LOWER(?) AND status='ACTIVE' AND user_id IS NULL")) {
                            ps.setLong(1, user.getUserId());
                            ps.setString(2, user.getEmail());
                            if (ps.executeUpdate() != 1) {
                                throw new SQLException("A matching unlinked active student record is required for a Student user");
                            }
                        }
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

    public boolean updatePassword(long userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash=? WHERE user_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean setStatus(long userId, String status) throws SQLException {
        String sql = "UPDATE users SET status=? WHERE user_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean emailExists(String email, long excludedId) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email=? AND user_id<>?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setLong(2, excludedId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public User setGoogleIdentity(User user, String googleId) throws SQLException {
        String sql = "UPDATE users SET google_id=COALESCE(google_id,?),"
                + " auth_provider=CASE WHEN auth_provider='LOCAL' THEN 'BOTH' ELSE auth_provider END"
                + " WHERE user_id=? AND status='ACTIVE'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, googleId);
            ps.setLong(2, user.getUserId());
            if (ps.executeUpdate() == 1) {
                user.setGoogleId(user.getGoogleId() == null ? googleId : user.getGoogleId());
                if ("LOCAL".equals(user.getAuthProvider())) user.setAuthProvider("BOTH");
                return user;
            }
            return null;
        }
    }

    public User createGoogleStudentAccount(String email, String googleId, String passwordHash) throws SQLException {
        String select = "SELECT st.student_id,st.full_name,st.user_id FROM students st"
                + " WHERE LOWER(st.email)=LOWER(?) AND st.status='ACTIVE' FOR UPDATE";
        String insertUser = "INSERT INTO users(full_name,email,password_hash,role,google_id,auth_provider,status)"
                + " VALUES(?,?,?,'STUDENT',?,'GOOGLE','ACTIVE')";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long studentId;
                String fullName;
                try (PreparedStatement ps = con.prepareStatement(select)) {
                    ps.setString(1, email);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getObject("user_id") != null) {
                            con.rollback();
                            return null;
                        }
                        studentId = rs.getLong("student_id");
                        fullName = rs.getString("full_name");
                    }
                }
                long userId;
                try (PreparedStatement ps = con.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, fullName);
                    ps.setString(2, email);
                    ps.setString(3, passwordHash);
                    ps.setString(4, googleId);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Unable to create student login account");
                        userId = keys.getLong(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement("UPDATE students SET user_id=? WHERE student_id=? AND user_id IS NULL")) {
                    ps.setLong(1, userId);
                    ps.setLong(2, studentId);
                    if (ps.executeUpdate() != 1) throw new SQLException("Unable to link the student login account");
                }
                con.commit();
                User user = new User();
                user.setUserId(userId);
                user.setFullName(fullName);
                user.setEmail(email);
                user.setRole("STUDENT");
                user.setStatus("ACTIVE");
                user.setGoogleId(googleId);
                user.setAuthProvider("GOOGLE");
                return user;
            } catch (SQLException exception) {
                con.rollback();
                throw exception;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getLong("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(rs.getString("role"));
        user.setAssignedClass(rs.getString("assigned_class"));
        user.setGoogleId(rs.getString("google_id"));
        user.setAuthProvider(rs.getString("auth_provider"));
        user.setStatus(rs.getString("status"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) user.setCreatedAt(created.toLocalDateTime());
        return user;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
