package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A reminder, optionally linked to a crop (null = general). */
@Entity(tableName = "reminders",
        foreignKeys = @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                onDelete = ForeignKey.SET_NULL),
        indices = {@Index("crop_id")})
public class Reminder {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "crop_id")
    public Integer cropId;
    public String title;
    @ColumnInfo(name = "date_time")
    public long dateTime;
}
