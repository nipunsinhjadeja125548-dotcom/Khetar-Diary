package com.khetardiary.app.data;

import androidx.room.Embedded;

public class AdvanceItem {
    @Embedded
    public Advance advance;
    public String workerName;
}
