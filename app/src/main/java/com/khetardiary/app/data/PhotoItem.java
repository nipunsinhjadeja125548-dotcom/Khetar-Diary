package com.khetardiary.app.data;

import androidx.room.Embedded;

public class PhotoItem {
    @Embedded
    public PhotoNote photo;
    public String cropName;
}
