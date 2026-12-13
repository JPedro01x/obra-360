package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.PrepararExportacaoTrabalhista;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspace/rh/trabalhista")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RH')")
public class PreparacaoTrabalhistaController {
    private final PrepararExportacaoTrabalhista preparation;

    public PreparacaoTrabalhistaController(PrepararExportacaoTrabalhista preparation) {
        this.preparation = preparation;
    }

    @GetMapping("/preparacao")
    public PrepararExportacaoTrabalhista.Preparacao status() {
        return preparation.consultar(TenantContext.getCurrentTenant());
    }

    @PostMapping("/exportar-folha")
    public ResponseEntity<byte[]> export(@Valid @RequestBody Export request, Authentication auth) {
        var file = preparation.exportar(TenantContext.getCurrentTenant(), request.folhaId(), request.confirmacao(), Long.valueOf(auth.getName()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file.nome())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType(file.tipoConteudo()))
                .body(file.conteudo());
    }

    public record Export(@NotNull @Positive Long folhaId, @NotBlank @Pattern(regexp = "EXPORTAR") String confirmacao) {}
}
