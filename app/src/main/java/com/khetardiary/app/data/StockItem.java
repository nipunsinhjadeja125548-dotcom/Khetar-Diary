package com.khetardiary.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** An item kept in the farm stock register (seeds, fertiliser, medicine ...). */
@Entity(tableName = "stock_items")
public class StockItem {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    /** seed / fertilizer / medicine / other */
    public String category;
    public String unit;
    public double qty;
}
