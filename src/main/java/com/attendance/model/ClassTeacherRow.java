package com.attendance.model;

import java.util.ArrayList;
import java.util.List;

public class ClassTeacherRow {
    private Student student;
    private List<AttendanceSummary> classrooms = new ArrayList<>();
    private int totalSessions;
    private int attendedSessions;
    private double overallPercentage;

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public List<AttendanceSummary> getClassrooms() { return classrooms; }
    public void setClassrooms(List<AttendanceSummary> classrooms) { this.classrooms = classrooms; }
    public int getTotalSessions() { return totalSessions; }
    public void setTotalSessions(int totalSessions) { this.totalSessions = totalSessions; }
    public int getAttendedSessions() { return attendedSessions; }
    public void setAttendedSessions(int attendedSessions) { this.attendedSessions = attendedSessions; }
    public double getOverallPercentage() { return overallPercentage; }
    public void setOverallPercentage(double overallPercentage) { this.overallPercentage = overallPercentage; }
}
