package com.khetardiary.app.data;

import androidx.room.Embedded;

public class AttendanceItem {
    @Embedded
    public Attendance attendance;
    public String workerName;
    public String cropName;
}
