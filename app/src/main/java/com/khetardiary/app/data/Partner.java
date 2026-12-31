package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A bhagiya (sharecropper / partner) in a crop. */
@Entity(tableName = "partners",
        foreignKeys = @ForeignKey(entity = Crop.class, parentColumns = "id", childColumns = "crop_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("crop_id")})
public class Partner {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "crop_id")
    public int cropId;
    public String name;
    @ColumnInfo(name = "income_share_percent")
    public double incomeSharePercent;
    @ColumnInfo(name = "expense_share_percent")
    public double expenseSharePercent;
    @ColumnInfo(name = "amount_taken")
    public double amountTaken;
}
