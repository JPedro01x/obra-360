package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.infrastructure.security.TenantContext;
import br.com.obra360.application.model.StatusMensageria;
import br.com.obra360.application.model.PaginaFalhasMensageria;
import br.com.obra360.application.model.ResultadoReprocessamentoMensageria;
import br.com.obra360.application.usecase.ConsultarStatusMensageria;
import br.com.obra360.application.usecase.ListarFalhasMensageria;
import br.com.obra360.application.usecase.ReprocessarFalhaMensageria;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/workspace/mensageria")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','AUDITOR')")
public class MensageriaController {
    private final ConsultarStatusMensageria consultarStatus;
    private final boolean enabled;
    private final ListarFalhasMensageria listarFalhas;
    private final ReprocessarFalhaMensageria reprocessarFalha;
    public MensageriaController(ConsultarStatusMensageria consultarStatus,@Value("${obra360.messaging.enabled:false}") boolean enabled,
        ListarFalhasMensageria listarFalhas, ReprocessarFalhaMensageria reprocessarFalha){
        this.consultarStatus=consultarStatus;this.enabled=enabled;this.listarFalhas=listarFalhas;this.reprocessarFalha=reprocessarFalha;
    }
    @GetMapping
    public StatusMensageria status(){
        Long tenant=TenantContext.getCurrentTenant();
        if (tenant == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED);
        return consultarStatus.executar(tenant, enabled);
    }
    @GetMapping("/falhas")
    public PaginaFalhasMensageria failures(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size){
        Long tenant=TenantContext.getCurrentTenant();
        if(tenant==null)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED);
        try{return listarFalhas.executar(tenant,page,size);}
        catch(IllegalArgumentException ex){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,ex.getMessage());}
    }
    @PostMapping("/falhas/{id}/reprocessar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA')")
    public ResultadoReprocessamentoMensageria replay(@PathVariable String id,org.springframework.security.core.Authentication actor){
        if(id==null||!id.matches("[0-9a-f-]{36}"))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        return reprocessarFalha.executar(TenantContext.getCurrentTenant(),id,Long.valueOf(actor.getName()));
    }
}
