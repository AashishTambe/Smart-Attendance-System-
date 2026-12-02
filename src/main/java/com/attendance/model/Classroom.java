package com.attendance.model;

import java.time.LocalDateTime;

public class Classroom {
    private long classroomId;
    private String classroomName;
    private String subjectName;
    private String className;
    private String joinCode;
    private long facultyId;
    private String status;
    private int enrolledStudentCount;
    private LocalDateTime createdAt;

    public long getClassroomId() { return classroomId; }
    public void setClassroomId(long classroomId) { this.classroomId = classroomId; }
    public String getClassroomName() { return classroomName; }
    public void setClassroomName(String classroomName) { this.classroomName = classroomName; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getJoinCode() { return joinCode; }
    public void setJoinCode(String joinCode) { this.joinCode = joinCode; }
    public long getFacultyId() { return facultyId; }
    public void setFacultyId(long facultyId) { this.facultyId = facultyId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getEnrolledStudentCount() { return enrolledStudentCount; }
    public void setEnrolledStudentCount(int enrolledStudentCount) { this.enrolledStudentCount = enrolledStudentCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
