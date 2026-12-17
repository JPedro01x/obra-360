package br.com.obra360.application.model;

import java.util.List;
public record WorkspaceRecordsPage(List<WorkspaceRecord> items, long total, int page, int size) {
    public WorkspaceRecordsPage { items = List.copyOf(items); }
}
