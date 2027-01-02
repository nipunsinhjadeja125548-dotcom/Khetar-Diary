package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A crop calendar / irrigation schedule task. */
@Entity(tableName = "calendar_tasks",
        foreignKeys = @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("crop_id")})
public class CalendarTask {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "crop_id")
    public int cropId;
    public String title;
    public long date;
    /** 0 = pending, 1 = done */
    public int done;
    /** 1 = generated automatically from a crop template */
    public int auto;
}
