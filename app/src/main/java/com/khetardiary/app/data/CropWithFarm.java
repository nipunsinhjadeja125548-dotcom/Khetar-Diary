package com.khetardiary.app.data;

import androidx.room.Embedded;

public class CropWithFarm {
    @Embedded
    public Crop crop;
    public String farmName;
}
