package com.khetardiary.app.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * One line of the party ledger.
 * type = "udhar": credit given to the party (they owe us more)
 * type = "jama":  payment received from the party
 */
@Entity(tableName = "party_entries",
        foreignKeys = @ForeignKey(entity = Party.class, parentColumns = "id", childColumns = "party_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("party_id")})
public class PartyEntry {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @ColumnInfo(name = "party_id")
    public int partyId;
    public String type;
    public double amount;
    public long date;
    public String note;
}
