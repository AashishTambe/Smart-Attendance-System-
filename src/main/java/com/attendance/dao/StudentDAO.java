package com.attendance.dao;

import com.attendance.model.Student;
import com.attendance.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {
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

    public boolean update(Student student) throws SQLException {
        String sql = "UPDATE students SET roll_number=?,full_name=?,class_name=?,department=?,email=?,status=? WHERE student_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, student);
            ps.setLong(7, student.getStudentId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean setStatus(long studentId, String status) throws SQLException {
        String sql = "UPDATE students SET status=? WHERE student_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, studentId);
            return ps.executeUpdate() == 1;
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
