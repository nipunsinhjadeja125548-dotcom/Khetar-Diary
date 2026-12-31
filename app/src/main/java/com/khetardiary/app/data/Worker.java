package com.khetardiary.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A farm worker / labourer. */
@Entity(tableName = "workers")
public class Worker {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String phone;
}
