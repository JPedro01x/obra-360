package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarRhDossie;
import br.com.obra360.application.port.out.RhDossiePort;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/workspace/rh")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RH')")
public class RhDossieController {
    private final GerenciarRhDossie dossie;

    @GetMapping("/documentos")
    public RhDossiePort.Page<RhDossiePort.Document> documentos(
            @RequestParam(required = false) Long funcionarioId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "false") boolean incluirArquivados,
            Authentication authentication) {
        return validar(() -> dossie.documentos(empresaId(), usuarioId(authentication), funcionarioId, page, size, incluirArquivados));
    }

    @PostMapping(value = "/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RhDossiePort.Document enviar(@RequestParam Long funcionarioId, @RequestParam String titulo,
            @RequestParam String categoria, @RequestParam(required = false) Long documentoAnteriorId,
            @RequestParam(required = false) LocalDate dataValidade, @RequestParam MultipartFile arquivo,
            Authentication authentication) throws IOException {
        String original = arquivo.getOriginalFilename();
        byte[] content = arquivo.getBytes();
        return validar(() -> dossie.enviar(empresaId(), usuarioId(authentication), funcionarioId, titulo, categoria,
                documentoAnteriorId, dataValidade, original, content));
    }

    @GetMapping("/documentos/{id}/arquivo")
    public ResponseEntity<ByteArrayResource> baixar(@PathVariable Long id, Authentication authentication) {
        var download = dossie.baixar(empresaId(), usuarioId(authentication), id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(download.nomeArquivo(), StandardCharsets.UTF_8).build().toString())
                .body(new ByteArrayResource(download.conteudo()));
    }

    @PatchMapping("/documentos/{id}/arquivo-status")
    public RhDossiePort.Document arquivar(@PathVariable Long id, @Valid @RequestBody ArchiveRequest request,
            Authentication authentication) {
        return validar(() -> dossie.arquivar(empresaId(), usuarioId(authentication), id,
                request.arquivado(), request.versao()));
    }

    @GetMapping("/historico")
    public RhDossiePort.Page<Map<String, Object>> historico(@RequestParam(required = false) Long funcionarioId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size,
            Authentication authentication) {
        return validar(() -> dossie.historico(empresaId(), usuarioId(authentication), funcionarioId, page, size));
    }

    private long empresaId() { return TenantContext.getCurrentTenant(); }
    private long usuarioId(Authentication authentication) { return Long.parseLong(authentication.getName()); }
    private <T> T validar(java.util.function.Supplier<T> work) {
        try { return work.get(); }
        catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    public record ArchiveRequest(@NotNull Boolean arquivado, @Min(0) long versao) { }
}
