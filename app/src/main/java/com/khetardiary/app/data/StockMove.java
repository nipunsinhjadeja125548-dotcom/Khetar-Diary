package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A stock in / out movement. type = "in" or "out". */
@Entity(tableName = "stock_moves",
        foreignKeys = @ForeignKey(entity = StockItem.class, parentColumns = "id", childColumns = "item_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("item_id")})
public class StockMove {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "item_id")
    public int itemId;
    public String type;
    public double qty;
    public long date;
    public String note;
}
