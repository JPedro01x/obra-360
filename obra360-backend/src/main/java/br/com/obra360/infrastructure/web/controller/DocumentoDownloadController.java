package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.exception.DocumentoArquivoIndisponivelException;
import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.exception.IntegridadeDocumentoDivergenteException;
import br.com.obra360.application.usecase.BaixarDocumentoProjeto;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/workspace/documentos")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','AUDITOR')")
public class DocumentoDownloadController {
    private final BaixarDocumentoProjeto baixarDocumento;

    public DocumentoDownloadController(BaixarDocumentoProjeto baixarDocumento) {
        this.baixarDocumento = baixarDocumento;
    }

    @GetMapping("/{id}/arquivo")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long id) throws IOException {
        try {
            var arquivo = baixarDocumento.executar(TenantContext.getCurrentTenant(), id);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                    .filename(arquivo.nomeArquivo(), StandardCharsets.UTF_8).build().toString())
                .body(new ByteArrayResource(arquivo.conteudo()));
        } catch (DocumentoOperacionalNaoEncontradoException | DocumentoArquivoIndisponivelException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                ex instanceof DocumentoArquivoIndisponivelException ? ex.getMessage() : null);
        } catch (IntegridadeDocumentoDivergenteException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
    }
}
