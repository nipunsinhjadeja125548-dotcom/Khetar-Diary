package com.khetardiary.app.data;

import androidx.room.Embedded;

public class ReminderItem {
    @Embedded
    public Reminder reminder;
    public String cropName;
}
