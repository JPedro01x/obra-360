package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.MedicaoFisicaComando;
import br.com.obra360.application.model.MedicaoFisicaRegistro;
import br.com.obra360.application.model.MedicaoFisicaItem;
import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.model.MedicaoFisicaAnexoConteudo;
import br.com.obra360.application.model.MedicaoFisicaHistoricoEvento;
import br.com.obra360.application.usecase.ConsultarDetalhesMedicaoFisica;
import br.com.obra360.application.usecase.GerenciarAnexosMedicaoFisica;
import br.com.obra360.application.usecase.GerenciarMedicaoFisica;
import br.com.obra360.application.usecase.ListMedicoesFisicas;
import br.com.obra360.application.usecase.ProjectNotFoundException;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.CacheControl;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController @RequestMapping("/api/v1/workspace/medicoes") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','FINANCEIRO','INCORPORADOR','AUDITOR')")
public class MedicaoFisicaController {
    private final ListMedicoesFisicas listMedicoes;
    private final ConsultarDetalhesMedicaoFisica consultarDetalhesMedicao;
    private final GerenciarMedicaoFisica gerenciarMedicaoFisica;
    private final GerenciarAnexosMedicaoFisica gerenciarAnexosMedicaoFisica;

    @GetMapping
    @Transactional(readOnly=true)
    public PageResult list(@RequestParam @Positive Long projetoObraId,
        @RequestParam(defaultValue="0") @Min(0) @Max(100000) int page) {
        try {
            var result=listMedicoes.execute(tenant(),projetoObraId,page);
            return new PageResult(result.items(),result.total(),result.page(),result.size());
        } catch(ProjectNotFoundException missing) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Projeto não encontrado nesta empresa.");
        }
    }

    @GetMapping("/{id}/historico")
    @Transactional(readOnly=true)
    public List<MedicaoFisicaHistoricoEvento> history(@PathVariable @Positive Long id) {
        return consultarDetalhesMedicao.historico(tenant(), id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/{id}/anexos")
    @Transactional(readOnly=true)
    public List<MedicaoFisicaAnexoResumo> attachments(@PathVariable @Positive Long id) {
        return consultarDetalhesMedicao.anexos(tenant(), id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping(value="/{id}/anexos",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public MedicaoFisicaAnexoResumo attach(@PathVariable @Positive Long id,@RequestParam("arquivo") MultipartFile file,Authentication auth) {
        if(file==null || file.isEmpty() || file.getSize()>20L*1024*1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Anexe um PDF, PNG ou JPEG de até 20 MB.");
        try {
            return gerenciarAnexosMedicaoFisica.anexar(tenant(), user(auth), id, file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch(IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch(IOException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Não foi possível ler o anexo enviado.");
        }
    }

    @GetMapping("/{id}/anexos/{attachmentId}/arquivo")
    @Transactional(readOnly=true)
    public ResponseEntity<ByteArrayResource> downloadAttachment(@PathVariable @Positive Long id,@PathVariable @Positive Long attachmentId) {
        MedicaoFisicaAnexoConteudo arquivo = gerenciarAnexosMedicaoFisica.baixar(tenant(), id, attachmentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(arquivo.mime())).cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,org.springframework.http.ContentDisposition.attachment().filename(arquivo.nomeArquivo(),StandardCharsets.UTF_8).build().toString())
            .body(new ByteArrayResource(arquivo.conteudo()));
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public MedicaoFisicaRegistro create(@Valid @RequestBody Request r,Authentication auth) {
        var comando = new MedicaoFisicaComando.Nova(r.projetoObraId(), r.etapaCronogramaId(), r.competencia(), r.descricao(),
            r.quantidade(), r.unidade(), r.percentualMedido(), r.valorMedido());
        return gerenciarMedicaoFisica.criar(tenant(), user(auth), comando);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public MedicaoFisicaRegistro update(@PathVariable @Positive Long id,@Valid @RequestBody UpdateRequest r,Authentication auth) {
        var comando = new MedicaoFisicaComando.Atualizacao(r.descricao(), r.quantidade(), r.unidade(), r.percentualMedido(), r.valorMedido());
        return gerenciarMedicaoFisica.atualizar(tenant(), user(auth), id, comando);
    }

    @PostMapping("/{id}/aprovar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ENGENHEIRO')")
    public MedicaoFisicaRegistro approve(@PathVariable @Positive Long id,Authentication auth) {
        return gerenciarMedicaoFisica.aprovar(tenant(), user(auth), id);
    }

    @PostMapping("/{id}/liberar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCEIRO')")
    public MedicaoFisicaRegistro release(@PathVariable @Positive Long id,Authentication auth) {
        return gerenciarMedicaoFisica.liberar(tenant(), user(auth), id);
    }

    private Long tenant(){Long t=TenantContext.getCurrentTenant();if(t==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return t;}
    private Long user(Authentication a){return Long.valueOf(a.getName());}
    public record Request(@NotNull @Positive Long projetoObraId,@NotNull @Positive Long etapaCronogramaId,
        @NotNull LocalDate competencia,@NotBlank @Size(max=2000) String descricao,
        @NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=11,fraction=4) BigDecimal quantidade,
        @NotBlank @Pattern(regexp="m|m2|m3|un|kg|t|h") String unidade,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal percentualMedido,
        @NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal valorMedido) {}
    public record UpdateRequest(@NotBlank @Size(max=2000) String descricao,
        @NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=11,fraction=4) BigDecimal quantidade,
        @NotBlank @Pattern(regexp="m|m2|m3|un|kg|t|h") String unidade,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal percentualMedido,
        @NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal valorMedido) {}
    public record PageResult(List<MedicaoFisicaItem> items,long total,int page,int size){}
}
