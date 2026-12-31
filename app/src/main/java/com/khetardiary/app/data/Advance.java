package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Money paid in advance to a worker. */
@Entity(tableName = "advances",
        foreignKeys = @ForeignKey(entity = Worker.class, parentColumns = "id", childColumns = "worker_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("worker_id")})
public class Advance {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "worker_id")
    public int workerId;
    public double amount;
    public long date;
    public String note;
}
