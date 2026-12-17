package br.com.obra360.application.model;

import java.util.List;

public record WorkspaceAuditPage(List<WorkspaceAuditActivity> items, long total, int page, int size) {
    public WorkspaceAuditPage {
        items = List.copyOf(items);
    }
}
