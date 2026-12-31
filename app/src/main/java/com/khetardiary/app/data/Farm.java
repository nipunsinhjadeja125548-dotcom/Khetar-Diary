package com.khetardiary.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A farm (khetar) owned by the farmer. */
@Entity(tableName = "farms")
public class Farm {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public double area;
    /** acre / hectare / guntha / bigha */
    public String unit;
    public String village;
    public String note;
    public long createdAt;
}
