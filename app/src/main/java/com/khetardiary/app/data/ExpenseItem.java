package com.khetardiary.app.data;

import androidx.room.Embedded;

public class ExpenseItem {
    @Embedded
    public Expense expense;
    public String cropName;
}
