package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.WorkspaceOption;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorkspaceOptionResponse(Long id, String nome, Long projetoObraId, String empreendimento) {
    public static WorkspaceOptionResponse from(WorkspaceOption option) {
        return new WorkspaceOptionResponse(option.id(), option.nome(), option.projetoObraId(), option.empreendimento());
    }
}
