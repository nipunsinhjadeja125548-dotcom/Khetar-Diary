package com.khetardiary.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A buyer, trader or supplier in the udhar / jama (party ledger) account. */
@Entity(tableName = "parties")
public class Party {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String phone;
    public String note;
}
