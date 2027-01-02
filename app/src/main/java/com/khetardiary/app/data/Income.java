package com.khetardiary.app.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Income from selling crop produce. */
@Entity(tableName = "incomes",
        foreignKeys = @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("crop_id")})
public class Income {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "crop_id")
    public int cropId;
    public double quantity;
    public double rate;
    public double amount;
    public long date;
    /** "paid" (money received) or "unpaid" (pending). */
    @NonNull
    @ColumnInfo(name = "payment_status", defaultValue = "'paid'")
    public String paymentStatus = "paid";
    public String note;
    /** Local path of the bill / receipt photo (nullable). */
    @ColumnInfo(name = "photo_path")
    public String photoPath;
    /** Reminder time for pending payment (0 = none). */
    @ColumnInfo(name = "due_date")
    public long dueDate;
}
