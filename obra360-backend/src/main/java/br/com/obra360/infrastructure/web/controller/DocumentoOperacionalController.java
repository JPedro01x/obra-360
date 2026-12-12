package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.exception.DocumentoOperacionalNaoEncontradoException;
import br.com.obra360.application.exception.DocumentoUploadInvalidoException;
import br.com.obra360.application.exception.TituloDocumentoVersaoDivergenteException;
import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.usecase.EnviarDocumentoProjeto;
import br.com.obra360.application.usecase.ArquivarDocumentoProjeto;
import br.com.obra360.application.usecase.BaixarDocumentoProjeto;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/workspace/documentos")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','AUDITOR')")
public class DocumentoOperacionalController {
    private final EnviarDocumentoProjeto enviarDocumento;
    private final ArquivarDocumentoProjeto arquivarDocumento;
    private final BaixarDocumentoProjeto baixarDocumento;

    public DocumentoOperacionalController(EnviarDocumentoProjeto enviarDocumento,
        ArquivarDocumentoProjeto arquivarDocumento, BaixarDocumentoProjeto baixarDocumento) {
        this.enviarDocumento = enviarDocumento;
        this.arquivarDocumento = arquivarDocumento;
        this.baixarDocumento = baixarDocumento;
    }

    @PostMapping("/{id}/arquivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO')")
    public void archive(@PathVariable Long id, @RequestBody ExclusaoCadastroController.Confirmation confirmation,
        Authentication authentication) {
        switch (arquivarDocumento.executar(TenantContext.getCurrentTenant(), id,
            Long.parseLong(authentication.getName()), confirmation.confirmacao())) {
            case NAO_ENCONTRADO -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            case TITULO_DIVERGENTE -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Confirme o título do documento.");
            case CONCLUIDO -> { }
        }
    }

    @GetMapping("/{id}/arquivo")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long id) throws java.io.IOException {
        try {
            var arquivo = baixarDocumento.executar(TenantContext.getCurrentTenant(), id);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                    .filename(arquivo.nome(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(new ByteArrayResource(arquivo.conteudo()));
        } catch (DocumentoOperacionalNaoEncontradoException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo indisponível.");
        } catch (BaixarDocumentoProjeto.IntegridadeDivergente ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Integridade do documento divergente. Solicite a revisão do arquivo.");
        }
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO')")
    public DocumentoProjeto upload(@RequestParam Long projetoObraId, @RequestParam String titulo,
        @RequestParam String tipoDocumento, @RequestParam(required = false) Long documentoAnteriorId,
        @RequestParam MultipartFile arquivo, Authentication authentication) throws java.io.IOException {
        try {
            return enviarDocumento.executar(TenantContext.getCurrentTenant(),
                Long.parseLong(authentication.getName()), projetoObraId, titulo, tipoDocumento,
                documentoAnteriorId, arquivo.getOriginalFilename(), arquivo.getBytes());
        } catch (DocumentoUploadInvalidoException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (TituloDocumentoVersaoDivergenteException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (DocumentoOperacionalNaoEncontradoException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
