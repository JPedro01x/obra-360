package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ProvisionamentoPort;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.LicencaEmpresaEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ProvisionamentoJpaAdapter implements ProvisionamentoPort {
    private final EntityManager em;
    private final PasswordEncoder encoder;

    public ProvisionamentoJpaAdapter(EntityManager em, PasswordEncoder encoder) {
        this.em = em;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public Long criar(NovaEmpresa dados) {
        var empresa = EmpresaEntity.builder().nomeFantasia(dados.nome()).razaoSocial(dados.razaoSocial())
            .cnpj(dados.cnpj()).ambienteDados(dados.ambiente()).build();
        em.persist(empresa);
        var administrador = UsuarioEntity.builder().empresaId(empresa.getId()).nome(dados.administrador())
            .email(dados.email()).senhaHash(encoder.encode(dados.senha())).perfil("SUPER_ADMIN").ativo(true).build();
        em.persist(administrador);
        salvarLicenca(empresa.getId(), dados.limites(), "MANUAL");
        em.persist(LogAuditoriaEntity.builder().empresaId(empresa.getId()).usuarioId(administrador.getId())
            .acao("PROVISIONAR_EMPRESA").entidadeAfetada("empresa").entidadeId(empresa.getId()).build());
        return empresa.getId();
    }

    @Override
    @Transactional
    public void ajustarLicenca(Long empresaId, Limites limites, String plano) {
        salvarLicenca(empresaId, limites, plano);
    }

    private void salvarLicenca(Long empresaId, Limites limites, String plano) {
        if (em.find(EmpresaEntity.class, empresaId, LockModeType.PESSIMISTIC_WRITE) == null) {
            throw new IllegalArgumentException("Empresa inexistente.");
        }
        var licenca = em.find(LicencaEmpresaEntity.class, empresaId);
        if (licenca == null) {
            licenca = new LicencaEmpresaEntity();
            licenca.setEmpresaId(empresaId);
            em.persist(licenca);
        }
        licenca.setPlano(plano);
        licenca.setLimiteUsuarios(limites.usuarios());
        licenca.setLimiteProjetos(limites.projetos());
        licenca.setLimiteModelos(limites.modelos());
        em.flush();
        em.persist(LogAuditoriaEntity.builder().empresaId(empresaId).acao("OPERADOR_AJUSTAR_LIMITES")
            .entidadeAfetada("licenca_empresa").entidadeId(empresaId).build());
    }
}
