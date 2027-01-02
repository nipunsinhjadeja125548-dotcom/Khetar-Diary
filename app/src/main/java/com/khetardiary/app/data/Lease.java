package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A leased-in or leased-out farm land agreement. */
@Entity(tableName = "leases")
public class Lease {
    @PrimaryKey(autoGenerate = true)
    public int id;
    /** Land owner / lessee name. */
    public String lessor;
    /** Linked farm id or 0. */
    @ColumnInfo(name = "farm_id")
    public int farmId;
    public double area;
    public String unit;
    @ColumnInfo(name = "start_date")
    public long startDate;
    @ColumnInfo(name = "end_date")
    public long endDate;
    /** Total rent agreed for the lease period. */
    @ColumnInfo(name = "rent_amount")
    public double rentAmount;
    public String note;
}
