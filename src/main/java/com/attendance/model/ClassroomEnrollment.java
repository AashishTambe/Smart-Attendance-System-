package com.attendance.model;

import java.time.LocalDateTime;

public class ClassroomEnrollment {
    private long enrollmentId;
    private long classroomId;
    private long studentId;
    private String rollNumber;
    private String studentName;
    private LocalDateTime joinedAt;

    public long getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(long enrollmentId) { this.enrollmentId = enrollmentId; }
    public long getClassroomId() { return classroomId; }
    public void setClassroomId(long classroomId) { this.classroomId = classroomId; }
    public long getStudentId() { return studentId; }
    public void setStudentId(long studentId) { this.studentId = studentId; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
}
