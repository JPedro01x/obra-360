package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.PrivacidadePort;
import br.com.obra360.domain.entity.AceiteTermosEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class PrivacidadeJpaAdapter implements PrivacidadePort {
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Preferencias consultar(Long usuarioId, String versao) {
        var acceptance = em.createQuery("from AceiteTermosEntity e where e.usuarioId=:usuario and e.versao=:versao", AceiteTermosEntity.class)
                .setParameter("usuario", usuarioId).setParameter("versao", versao).setMaxResults(1).getResultStream().findFirst().orElse(null);
        return new Preferencias(acceptance != null, acceptance != null && acceptance.aceitaMarketing());
    }

    @Override
    @Transactional
    public Resultado salvar(Long usuarioId, Long empresaId, String versao, boolean aceitou, boolean marketing) {
        var user = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || !empresaId.equals(user.getEmpresaId())) return Resultado.USUARIO_FORA_DA_EMPRESA;
        var acceptance = em.createQuery("from AceiteTermosEntity e where e.usuarioId=:usuario and e.versao=:versao", AceiteTermosEntity.class)
                .setParameter("usuario", usuarioId).setParameter("versao", versao).setMaxResults(1).getResultStream().findFirst().orElse(null);
        if (acceptance == null) {
            if (!aceitou) return Resultado.ACEITE_NECESSARIO;
            acceptance = new AceiteTermosEntity(usuarioId, versao);
            em.persist(acceptance);
        }
        acceptance.definirMarketing(marketing);
        return Resultado.SALVO;
    }
}
