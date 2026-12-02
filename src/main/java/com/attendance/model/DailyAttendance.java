package com.attendance.model;

public class DailyAttendance {
    private String date;
    private int sessions;
    private int present;

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public int getSessions() { return sessions; }
    public void setSessions(int sessions) { this.sessions = sessions; }
    public int getPresent() { return present; }
    public void setPresent(int present) { this.present = present; }
}
