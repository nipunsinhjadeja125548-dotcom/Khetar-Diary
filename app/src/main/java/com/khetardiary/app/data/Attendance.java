package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** One day of attendance for a worker on a crop, with that day's wage. */
@Entity(tableName = "attendance",
        foreignKeys = {
                @ForeignKey(entity = Worker.class, parentColumns = "id", childColumns = "worker_id",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                        onDelete = ForeignKey.CASCADE)
        },
        indices = {@Index("worker_id"), @Index("crop_id")})
public class Attendance {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "worker_id")
    public int workerId;
    @ColumnInfo(name = "crop_id")
    public int cropId;
    public long date;
    public double wage;
}
