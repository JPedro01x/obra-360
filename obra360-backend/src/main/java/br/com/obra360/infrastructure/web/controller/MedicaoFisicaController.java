package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.MedicaoFisicaItem;
import br.com.obra360.application.port.out.GerenciarMedicoesFisicasPort;
import br.com.obra360.application.usecase.GerenciarMedicoesFisicas;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace/medicoes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','FINANCEIRO','INCORPORADOR','AUDITOR')")
public class MedicaoFisicaController {
    private final GerenciarMedicoesFisicas medicao;

    @GetMapping
    public PageResult listar(@RequestParam @Positive Long projetoObraId, @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page) {
        var result = medicao.listar(tenant(), projetoObraId, page);
        return new PageResult(result.items(), result.total(), result.page(), result.size());
    }

    @GetMapping("/{id}/historico")
    public List<GerenciarMedicoesFisicasPort.Evento> historico(@PathVariable @Positive Long id) { return medicao.historico(tenant(), id); }

    @GetMapping("/{id}/anexos")
    public List<GerenciarMedicoesFisicasPort.Anexo> anexos(@PathVariable @Positive Long id) { return medicao.anexos(tenant(), id); }

    @PostMapping(value = "/{id}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public GerenciarMedicoesFisicasPort.Anexo anexar(@PathVariable @Positive Long id,
            @RequestParam("arquivo") MultipartFile file, Authentication authentication) {
        try {
            return medicao.anexar(tenant(), user(authentication), id, file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Não foi possível ler o anexo enviado.");
        }
    }

    @GetMapping("/{id}/anexos/{attachmentId}/arquivo")
    public ResponseEntity<ByteArrayResource> baixarAnexo(@PathVariable @Positive Long id, @PathVariable @Positive Long attachmentId) {
        var file = medicao.baixarAnexo(tenant(), id, attachmentId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.mime())).cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.nomeArquivo(), StandardCharsets.UTF_8).build().toString())
                .body(new ByteArrayResource(file.conteudo()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public GerenciarMedicoesFisicasPort.Medicao criar(@Valid @RequestBody Request request, Authentication authentication) {
        return medicao.criar(tenant(), user(authentication), new GerenciarMedicoesFisicasPort.NovaMedicao(request.projetoObraId(),
                request.etapaCronogramaId(), request.competencia(), request.descricao(), request.quantidade(), request.unidade(),
                request.percentualMedido(), request.valorMedido()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public GerenciarMedicoesFisicasPort.Medicao atualizar(@PathVariable @Positive Long id,
            @Valid @RequestBody UpdateRequest request, Authentication authentication) {
        return medicao.atualizar(tenant(), user(authentication), id, new GerenciarMedicoesFisicasPort.EdicaoMedicao(
                request.descricao(), request.quantidade(), request.unidade(), request.percentualMedido(), request.valorMedido()));
    }

    @PostMapping("/{id}/aprovar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ENGENHEIRO')")
    public GerenciarMedicoesFisicasPort.Medicao aprovar(@PathVariable @Positive Long id, Authentication authentication) {
        return medicao.aprovar(tenant(), user(authentication), id);
    }

    @PostMapping("/{id}/liberar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCEIRO')")
    public GerenciarMedicoesFisicasPort.Medicao liberar(@PathVariable @Positive Long id, Authentication authentication) {
        return medicao.liberar(tenant(), user(authentication), id);
    }

    private long tenant() {
        Long tenant = TenantContext.getCurrentTenant();
        if (tenant == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return tenant;
    }
    private long user(Authentication authentication) { return Long.parseLong(authentication.getName()); }

    public record Request(@NotNull @Positive Long projetoObraId, @NotNull @Positive Long etapaCronogramaId,
            @NotNull LocalDate competencia, @NotBlank @Size(max = 2000) String descricao,
            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 11, fraction = 4) BigDecimal quantidade,
            @NotBlank @Pattern(regexp = "m|m2|m3|un|kg|t|h") String unidade,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percentualMedido,
            @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal valorMedido) { }
    public record UpdateRequest(@NotBlank @Size(max = 2000) String descricao,
            @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 11, fraction = 4) BigDecimal quantidade,
            @NotBlank @Pattern(regexp = "m|m2|m3|un|kg|t|h") String unidade,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percentualMedido,
            @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal valorMedido) { }
    public record PageResult(List<MedicaoFisicaItem> items, long total, int page, int size) { }
}
