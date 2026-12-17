package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.ArquivoExportacaoFolha;
import br.com.obra360.application.model.StatusPreparacaoTrabalhista;
import br.com.obra360.application.usecase.ConsultarPreparacaoTrabalhista;
import br.com.obra360.application.usecase.ExportarFolhaParaContabilidade;
import br.com.obra360.application.usecase.PreparacaoTrabalhistaException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;

/** Accounting handoff only. No legal calculations, signing, or government transmission. */
@RestController
@RequestMapping("/api/v1/workspace/rh/trabalhista")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','RH')")
public class PreparacaoTrabalhistaController {
    private final ConsultarPreparacaoTrabalhista consultarPreparacaoTrabalhista;
    private final ExportarFolhaParaContabilidade exportarFolhaParaContabilidade;

    public PreparacaoTrabalhistaController(ConsultarPreparacaoTrabalhista consultarPreparacaoTrabalhista,
            ExportarFolhaParaContabilidade exportarFolhaParaContabilidade) {
        this.consultarPreparacaoTrabalhista = consultarPreparacaoTrabalhista;
        this.exportarFolhaParaContabilidade = exportarFolhaParaContabilidade;
    }

    @GetMapping("/preparacao")
    public StatusPreparacaoTrabalhista status() {
        return consultarPreparacaoTrabalhista.executar();
    }

    @PostMapping("/exportar-folha")
    public ResponseEntity<byte[]> export(@Valid @RequestBody Export request, Authentication authentication) {
        long actor = Long.valueOf(authentication.getName());
        long folhaId = request.folhaId();
        ArquivoExportacaoFolha arquivo;
        try {
            arquivo = exportarFolhaParaContabilidade.executar(folhaId, actor);
        } catch (PreparacaoTrabalhistaException exception) {
            throw switch (exception.motivo()) {
                case FOLHA_NAO_ENCONTRADA -> new ResponseStatusException(HttpStatus.NOT_FOUND);
                case FOLHA_NAO_FECHADA -> new ResponseStatusException(HttpStatus.CONFLICT,
                    "Feche e confira a folha antes de exportar para a contabilidade.");
                case LIMITE_EXCEDIDO -> new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Acima de 10 mil lançamentos, solicite exportação assistida.");
            };
        }
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=" + arquivo.nomeArquivo())
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(arquivo.conteudo());
    }

    public record Export(@NotNull @Positive Long folhaId, @NotBlank @Pattern(regexp = "EXPORTAR") String confirmacao) {}
}
