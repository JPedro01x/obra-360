package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.WorkspaceRecord;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Map;

public record WorkspaceRecordResponse(Long id, @JsonIgnore Map<String, Object> attributes) {
    public static WorkspaceRecordResponse from(WorkspaceRecord record) {
        return new WorkspaceRecordResponse(record.id(), record.attributes());
    }

    @JsonAnyGetter
    public Map<String, Object> flattenedAttributes() {
        return attributes;
    }
}
