package com.skillbridge.android.model;

import java.io.Serializable;

public class AvailabilitySlot implements Serializable {
    public int id;
    public int userId;
    public String dayOfWeek;
    public String startTime;
    public String endTime;
    public String preferredMode;

    public String formatDisplay() {
        return dayOfWeek + " " + startTime + " - " + endTime + " (" + preferredMode + ")";
    }
}
