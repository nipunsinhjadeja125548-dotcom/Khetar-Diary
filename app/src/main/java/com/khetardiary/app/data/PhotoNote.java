package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A crop photo with a note (e.g. disease observation). */
@Entity(tableName = "photos",
        foreignKeys = @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("crop_id")})
public class PhotoNote {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "crop_id")
    public int cropId;
    @ColumnInfo(name = "photo_path")
    public String photoPath;
    public String note;
    public long date;
}
