package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A repayment / recovery against a loan. */
@Entity(tableName = "loan_payments",
        foreignKeys = @ForeignKey(entity = Loan.class, parentColumns = "id", childColumns = "loan_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("loan_id")})
public class LoanPayment {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "loan_id")
    public int loanId;
    public double amount;
    public long date;
    public String note;
}
