package com.example.playinkodi.history;

public class HistoryItem {
    private final int id;
    private final String url;
    private final String title;
    private final long visitedAt;

    public HistoryItem(int id, String url, String title, long visitedAt) {
        this.id = id;
        this.url = url;
        this.title = title;
        this.visitedAt = visitedAt;
    }

    public int getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public long getVisitedAt() {
        return visitedAt;
    }
}
