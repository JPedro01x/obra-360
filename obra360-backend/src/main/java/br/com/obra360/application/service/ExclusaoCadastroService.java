package br.com.obra360.application.service;

import br.com.obra360.domain.entity.*;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service @Transactional
public class ExclusaoCadastroService {
    private final EntityManager em;
    private final OperacaoService operations;
    public ExclusaoCadastroService(EntityManager em,OperacaoService operations) {this.em=em;this.operations=operations;}
    private void confirm(String provided,String current) {
        if(provided==null || !provided.trim().equals(current))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Digite o nome atual do cadastro para confirmar o arquivamento.");
    }
    public void project(Long id,String confirmation,Long actor) {
        var project=em.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",ProjetoObraEntity.class).setParameter("id",id).setParameter("tenant",TenantContext.getCurrentTenant()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst().orElse(null);
        if(project==null || !TenantContext.getCurrentTenant().equals(project.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        confirm(confirmation,project.getNome());
        if (project.isArquivado()) return;
        project.setArquivado(true);
        operations.audit("ARQUIVAR_PROJETO","projeto_obra",id,actor);
    }
    public void supplier(Long id,String confirmation,Long actor) {
        var supplier=em.createQuery("select f from FornecedorB2BEntity f where f.id=:id and f.empresaId=:tenant",FornecedorB2BEntity.class).setParameter("id",id).setParameter("tenant",TenantContext.getCurrentTenant()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst().orElse(null);
        if(supplier==null || !TenantContext.getCurrentTenant().equals(supplier.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        confirm(confirmation,supplier.getRazaoSocial());
        if (supplier.isArquivado()) return;
        supplier.setArquivado(true);
        operations.audit("ARQUIVAR_FORNECEDOR","fornecedor_b2b",id,actor);
    }
    public void stock(Long id,String confirmation,Long actor) {
        var item=operations.stock(id,true);
        confirm(confirmation,item.getNome());
        if (item.isArquivado()) return;
        item.setArquivado(true);
        operations.audit("ARQUIVAR_MATERIAL","item_estoque",id,actor);
    }
    public void team(Long id,String confirmation,Long actor) {
        // All team mutations use project -> team lock order.
        var team=operations.team(id);
        confirm(confirmation,team.getNomeEquipe());
        if (team.isArquivado()) return;
        team.setArquivado(true);
        operations.audit("ARQUIVAR_EQUIPE","equipe_trabalho",id,actor);
    }
}
