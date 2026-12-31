package com.khetardiary.app.data;

import androidx.room.Embedded;

public class IncomeItem {
    @Embedded
    public Income income;
    public String cropName;
}
