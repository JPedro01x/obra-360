package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarExportacaoEmpresa;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.nio.file.Files;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class ExportacaoEmpresaController {
    private final GerenciarExportacaoEmpresa export;

    @PostMapping("/api/v1/workspace/exportar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<byte[]> export(@Valid @RequestBody Proof proof, Authentication auth,
                                         HttpServletRequest request) throws IOException {
        byte[] bytes = export.exportarAgora(TenantContext.getCurrentTenant(), usuarioId(auth), proof.senha(), request.getRemoteAddr());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/zip"))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=obra360-empresa.zip")
                .body(bytes);
    }

    @PostMapping("/api/v1/workspace/exportacoes")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public br.com.obra360.application.port.out.ExportacaoEmpresaPort.Job start(
            @Valid @RequestBody Proof proof, Authentication auth, HttpServletRequest request) {
        return export.iniciar(TenantContext.getCurrentTenant(), usuarioId(auth), proof.senha(), request.getRemoteAddr());
    }

    @GetMapping("/api/v1/workspace/exportacoes")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public java.util.List<br.com.obra360.application.port.out.ExportacaoEmpresaPort.Job> list() {
        return export.listar(TenantContext.getCurrentTenant());
    }

    @GetMapping("/api/v1/workspace/exportacoes/{id}/arquivo")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<FileSystemResource> download(@PathVariable String id, Authentication auth) throws IOException {
        var file = export.baixar(id, TenantContext.getCurrentTenant(), usuarioId(auth));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/zip"))
                .cacheControl(CacheControl.noStore()).contentLength(Files.size(file))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=obra360-empresa.zip")
                .body(new FileSystemResource(file));
    }

    private Long usuarioId(Authentication auth) { return Long.valueOf(auth.getName()); }

    public record Proof(@NotBlank @Size(max = 200) String senha) {}
}
