package com.khetardiary.app.data;

import androidx.room.Embedded;

public class WorkerSummary {
    @Embedded
    public Worker worker;
    public double totalWages;
    public double totalAdvance;

    public double balance() {
        return totalWages - totalAdvance;
    }
}
