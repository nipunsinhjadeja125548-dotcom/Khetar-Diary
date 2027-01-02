package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A crop / season grown on a farm. */
@Entity(tableName = "crops",
        foreignKeys = @ForeignKey(entity = Farm.class, parentColumns = "id", childColumns = "farm_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("farm_id")})
public class Crop {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "farm_id")
    public int farmId;
    public String name;
    /** kharif / rabi / summer / perennial */
    public String season;
    @ColumnInfo(name = "start_date")
    public long startDate;
    /** Planned budget for this crop (0 = not set). */
    public double budget;
}
