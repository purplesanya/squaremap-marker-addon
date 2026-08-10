package com.example.mapaddon;

import java.util.ArrayList;
import java.util.List;

public class MarkerData {
    public List<SavedMarker> markers = new ArrayList<>();

    public static class SavedMarker {
        public String uuid;
        public String worldId;
        public int x;
        public int z;
        public String name;
        public String iconType; // "color" or "url"
        public String iconValue;

        // NEW FIELDS
        public String category; // e.g. "Bases"
        public String creator;  // e.g. "Player123"
        public long timestamp;  // Time of creation

        public SavedMarker(String uuid, String worldId, int x, int z, String name, String iconType, String iconValue, String category, String creator, long timestamp) {
            this.uuid = uuid;
            this.worldId = worldId;
            this.x = x;
            this.z = z;
            this.name = name;
            this.iconType = iconType;
            this.iconValue = iconValue;
            this.category = category;
            this.creator = creator;
            this.timestamp = timestamp;
        }
    }
}