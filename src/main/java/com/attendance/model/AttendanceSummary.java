package com.attendance.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class AttendanceSummary {
    private long classroomId;
    private long studentId;
    private String rollNumber;
    private String studentName;
    private String classroomName;
    private String subjectName;
    private int totalSessions;
    private int attendedSessions;
    private int missedSessions;
    private double attendancePercentage;
    private int enrolledClassrooms;
    private String sessionName;
    private LocalDate sessionDate;
    private LocalTime sessionTime;
    private String status;

    public long getClassroomId() { return classroomId; }
    public void setClassroomId(long classroomId) { this.classroomId = classroomId; }
    public long getStudentId() { return studentId; }
    public void setStudentId(long studentId) { this.studentId = studentId; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getClassroomName() { return classroomName; }
    public void setClassroomName(String classroomName) { this.classroomName = classroomName; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public int getTotalSessions() { return totalSessions; }
    public void setTotalSessions(int totalSessions) { this.totalSessions = totalSessions; }
    public int getAttendedSessions() { return attendedSessions; }
    public void setAttendedSessions(int attendedSessions) { this.attendedSessions = attendedSessions; }
    public int getMissedSessions() { return missedSessions; }
    public void setMissedSessions(int missedSessions) { this.missedSessions = missedSessions; }
    public double getAttendancePercentage() { return attendancePercentage; }
    public void setAttendancePercentage(double attendancePercentage) { this.attendancePercentage = attendancePercentage; }
    public int getEnrolledClassrooms() { return enrolledClassrooms; }
    public void setEnrolledClassrooms(int enrolledClassrooms) { this.enrolledClassrooms = enrolledClassrooms; }
    public String getSessionName() { return sessionName; }
    public void setSessionName(String sessionName) { this.sessionName = sessionName; }
    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }
    public LocalTime getSessionTime() { return sessionTime; }
    public void setSessionTime(LocalTime sessionTime) { this.sessionTime = sessionTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
