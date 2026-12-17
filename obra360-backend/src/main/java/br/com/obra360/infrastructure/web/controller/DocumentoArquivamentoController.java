package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.exception.ConfirmacaoDocumentoInvalidaException;
import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.usecase.ArquivarDocumentoProjeto;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/workspace/documentos")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','AUDITOR')")
public class DocumentoArquivamentoController {
    private final ArquivarDocumentoProjeto arquivarDocumento;

    public DocumentoArquivamentoController(ArquivarDocumentoProjeto arquivarDocumento) {
        this.arquivarDocumento = arquivarDocumento;
    }

    @PostMapping("/{id}/arquivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO')")
    public void archive(@PathVariable Long id,
        @RequestBody ExclusaoCadastroController.Confirmation confirmation, Authentication auth) {
        try {
            arquivarDocumento.executar(TenantContext.getCurrentTenant(), id,
                confirmation.confirmacao(), Long.parseLong(auth.getName()));
        } catch (DocumentoOperacionalNaoEncontradoException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        } catch (ConfirmacaoDocumentoInvalidaException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
    }
}
