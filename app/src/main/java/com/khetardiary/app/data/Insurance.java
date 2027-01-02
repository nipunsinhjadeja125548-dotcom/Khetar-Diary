package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Crop insurance or government subsidy record. kind = "insurance" or "subsidy". */
@Entity(tableName = "insurances")
public class Insurance {
    @PrimaryKey(autoGenerate = true)
    public int id;
    /** Crop id, or 0 when not linked to a crop. */
    @ColumnInfo(name = "crop_id")
    public int cropId;
    public String kind;
    public String title;
    @ColumnInfo(name = "ref_no")
    public String refNo;
    public double amount;
    /** Date of application / due date. */
    public long date;
    /** "pending" or "done" */
    public String status;
    public String note;
}
