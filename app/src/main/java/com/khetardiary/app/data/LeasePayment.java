package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A rent payment against a lease. */
@Entity(tableName = "lease_payments",
        foreignKeys = @ForeignKey(entity = Lease.class, parentColumns = "id", childColumns = "lease_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("lease_id")})
public class LeasePayment {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "lease_id")
    public int leaseId;
    public double amount;
    public long date;
    public String note;
}
