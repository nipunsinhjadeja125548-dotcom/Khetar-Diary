package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A loan / credit taken or given. direction = "taken" (we borrowed) or "given" (we lent). */
@Entity(tableName = "loans")
public class Loan {
    @PrimaryKey(autoGenerate = true)
    public int id;
    /** Lender / borrower name. */
    public String lender;
    public String direction;
    public double principal;
    /** Annual simple interest rate in percent (0 = no interest). */
    @ColumnInfo(name = "interest_rate")
    public double interestRate;
    @ColumnInfo(name = "start_date")
    public long startDate;
    public String note;
}
