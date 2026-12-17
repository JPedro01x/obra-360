package br.com.obra360.application.model;

import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;

public record WorkspaceRecord(Long id, Map<String, Object> attributes) {
    public WorkspaceRecord {
        attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }
}
