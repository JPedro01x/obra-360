package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.CronogramaPort.Dados;
import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import br.com.obra360.application.usecase.GerenciarCronograma;
import br.com.obra360.application.port.out.GestaoComplementarPort;
import br.com.obra360.application.usecase.GerenciarUnidadesECotacoes;

import br.com.obra360.domain.entity.*;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;

@RestController @RequestMapping("/api/v1/workspace") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO')")
public class GestaoComplementarController {
    private final br.com.obra360.application.service.QualidadeService qualityService;
    private final br.com.obra360.application.service.GarantiaWorkflowService warrantyService;
    private final GerenciarCronograma cronograma;
    private final GerenciarUnidadesECotacoes gestao;

    @PostMapping("/cronograma")
    @ResponseStatus(HttpStatus.CREATED)
    public Etapa stage(@Valid @RequestBody StageRequest r, Authentication a) {
        var dados = new Dados(r.nomeEtapa(), r.ordemExecucao(), r.dataInicioPrevista(), r.dataFimPrevista());
        return cronograma.criar(r.projetoObraId(), dados, Long.valueOf(a.getName()));
    }

    @PatchMapping("/cronograma/{id}")
    public Etapa updateStage(@PathVariable Long id, @Valid @RequestBody StageUpdate r, Authentication a) {
        var dados = new Dados(r.nomeEtapa(), r.ordemExecucao(), r.dataInicioPrevista(), r.dataFimPrevista());
        return cronograma.editar(id, dados, Long.valueOf(a.getName()));
    }

    @PatchMapping("/cronograma/{id}/progresso")
    public Etapa progress(@PathVariable Long id, @Valid @RequestBody ProgressRequest r, Authentication a) {
        return cronograma.atualizarProgresso(id, r.percentualExecutado(), Long.valueOf(a.getName()));
    }

    @PostMapping(value="/qualidade",consumes="application/json") @ResponseStatus(HttpStatus.CREATED)
    public OcorrenciaQualidadeEntity quality(@Valid @RequestBody QualityRequest r,Authentication a) {
        return qualityService.create(r.projetoObraId(),r.responsavelId(),r.titulo(),r.normaRegulamentadora(),r.grauSeveridade(),null,Long.valueOf(a.getName()));
    }
    @PostMapping(value="/qualidade",consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED)
    public OcorrenciaQualidadeEntity qualityWithPhoto(@Valid @RequestPart("dados") QualityRequest r,
        @RequestPart(value="arquivo",required=false) org.springframework.web.multipart.MultipartFile file,Authentication a) {
        return qualityService.create(r.projetoObraId(),r.responsavelId(),r.titulo(),r.normaRegulamentadora(),r.grauSeveridade(),file,Long.valueOf(a.getName()));
    }
    @PatchMapping("/qualidade/{id}/status")
    public OcorrenciaQualidadeEntity qualityStatus(@PathVariable Long id,@Valid @RequestBody QualityStatusRequest r,Authentication a) {
        return qualityService.state(id,r.status(),Long.valueOf(a.getName()));
    }
    @PostMapping("/unidades") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public GestaoComplementarPort.Unidade unit(@Valid @RequestBody UnitRequest r,Authentication a) {
        return gestao.criarUnidade(TenantContext.getCurrentTenant(), r.projetoObraId(), r.codigoUnidade(),
                r.areaPrivativaM2(), r.valorTabela(), Long.valueOf(a.getName()));
    }
    @PatchMapping("/unidades/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public GestaoComplementarPort.Unidade unitStatus(@PathVariable Long id,@Valid @RequestBody UnitStatusRequest r,Authentication a) {
        return gestao.atualizarStatusUnidade(TenantContext.getCurrentTenant(), id, r.situacaoEsperada(),
                r.status(), Long.valueOf(a.getName()));
    }
    @PostMapping("/cotacoes") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','FINANCEIRO','INCORPORADOR')")
    public GestaoComplementarPort.Cotacao quote(@Valid @RequestBody QuoteRequest r,Authentication a) {
        return gestao.criarCotacao(TenantContext.getCurrentTenant(), r.fornecedorB2bId(), r.codigoCotacao(),
                r.valorProposta(), r.prazoEntregaDias(), Long.valueOf(a.getName()));
    }
    @PostMapping("/garantias") @ResponseStatus(HttpStatus.CREATED)
    public GarantiaPosVendaEntity warranty(@Valid @RequestBody WarrantyRequest r,Authentication a) {
        return warrantyService.create(r.unidadeImobiliariaId(),r.usuarioClienteId(),r.descricaoDefeito(),r.categoriaDefeito(),Long.valueOf(a.getName()));
    }
    @PatchMapping("/garantias/{id}/status")
    public GarantiaPosVendaEntity warrantyStatus(@PathVariable Long id,@Valid @RequestBody WarrantyStatusRequest r,Authentication a) {
        return warrantyService.state(id,r.status(),Long.valueOf(a.getName()));
    }
    public record StageRequest(@NotNull @Positive Long projetoObraId,@NotBlank @Size(max=200) String nomeEtapa,@Min(1) @Max(100000) int ordemExecucao,@NotNull LocalDate dataInicioPrevista,@NotNull LocalDate dataFimPrevista) {}
    public record StageUpdate(@NotBlank @Size(max=200) String nomeEtapa,@Min(1) @Max(100000) int ordemExecucao,@NotNull LocalDate dataInicioPrevista,@NotNull LocalDate dataFimPrevista) {}
    public record ProgressRequest(@NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal percentualExecutado) {}
    public record QualityRequest(@NotNull @Positive Long projetoObraId,@NotNull @Positive Long responsavelId,@NotBlank @Size(max=200) String titulo,@NotBlank @Size(max=30) String normaRegulamentadora,@NotBlank @Pattern(regexp="BAIXA|MEDIA|ALTA|CRITICA") String grauSeveridade) {}
    public record QualityStatusRequest(@NotBlank @Pattern(regexp="PENDENTE|EM_ANDAMENTO|RESOLVIDO") String status) {}
    public record UnitRequest(@NotNull @Positive Long projetoObraId,@NotBlank @Size(max=30) String codigoUnidade,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=6,fraction=4) BigDecimal areaPrivativaM2,@NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal valorTabela) {}
    public record UnitStatusRequest(@NotBlank @Pattern(regexp="DISPONIVEL|RESERVADO|VENDIDO") String status,@NotBlank @Pattern(regexp="DISPONIVEL|RESERVADO|VENDIDO") String situacaoEsperada) {}
    public record QuoteRequest(@NotNull @Positive Long fornecedorB2bId,@NotBlank @Size(max=30) String codigoCotacao,@NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal valorProposta,@Min(0) @Max(3650) int prazoEntregaDias) {}
    public record WarrantyRequest(@NotNull @Positive Long unidadeImobiliariaId,@NotNull @Positive Long usuarioClienteId,@NotBlank @Size(max=10000) String descricaoDefeito,@NotBlank @Size(max=50) String categoriaDefeito) {}
    public record WarrantyStatusRequest(@NotBlank @Pattern(regexp="ABERTO|EM_ATENDIMENTO|CONCLUIDO") String status) {}
}
