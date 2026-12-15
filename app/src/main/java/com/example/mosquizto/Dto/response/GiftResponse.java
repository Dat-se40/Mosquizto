package com.example.mosquizto.Dto.response;

import java.util.List;

public class GiftResponse {
    private int featureVersion;
    private String title;
    private String message;
    private List<String> items;

    public int getFeatureVersion() { return featureVersion; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public List<String> getItems() { return items; }

    public boolean isSupported() {
        return featureVersion == 1 && title != null && !title.trim().isEmpty()
                && message != null && items != null && !items.contains(null);
    }
}
