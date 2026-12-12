package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.LicencaPort;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.LicencaEmpresaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class LicencaJpaAdapter implements LicencaPort {
    private final EntityManager em;

    private LicencaEmpresaEntity limits(Long tenant,boolean lock){
        var company=em.find(EmpresaEntity.class,tenant,lock?LockModeType.PESSIMISTIC_WRITE:LockModeType.NONE);
        if(company==null)throw new br.com.obra360.domain.exception.RecursoNaoEncontradoException("Operação indisponível.");
        var l=em.find(LicencaEmpresaEntity.class,tenant);if(l==null){l=new LicencaEmpresaEntity();l.setEmpresaId(tenant);}return l;
    }
    private long count(String entity,Long tenant,String extra){return em.createQuery("select count(e) from "+entity+" e where e.empresaId=:t"+extra,Long.class).setParameter("t",tenant).getSingleResult();}
    private long pending(Long t){return em.createQuery("select count(c) from ConviteEntity c where c.empresaId=:t and c.usado=false and c.revogado=false and c.expiraEm>:now",Long.class).setParameter("t",t).setParameter("now",OffsetDateTime.now()).getSingleResult();}

    @Override
    @Transactional
    public Consumo bloquearEConsultar(Long empresaId, Recurso recurso) {
        var licenca = limits(empresaId, true);
        return switch (recurso) {
            case USUARIO -> new Consumo(count("UsuarioEntity", empresaId, " and e.ativo=true") + pending(empresaId),
                licenca.getLimiteUsuarios());
            case OBRA -> new Consumo(count("ProjetoObraEntity", empresaId, ""), licenca.getLimiteProjetos());
            case MODELO -> new Consumo(count("ModeloObraEntity", empresaId, ""), licenca.getLimiteModelos());
        };
    }

    @Override
    @Transactional(readOnly = true)
    public Uso consultar(Long empresaId) {
        var licenca = limits(empresaId, false);
        return new Uso(licenca.getPlano(), count("UsuarioEntity", empresaId, " and e.ativo=true"), pending(empresaId),
            count("ProjetoObraEntity", empresaId, ""), count("ModeloObraEntity", empresaId, ""),
            licenca.getLimiteUsuarios(), licenca.getLimiteProjetos(), licenca.getLimiteModelos());
    }
}