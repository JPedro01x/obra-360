package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.AcessoFuncionarioPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.RhFuncionarioEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class AcessoFuncionarioJpaAdapter implements AcessoFuncionarioPort {
    private final EntityManager em;
    private final PasswordEncoder encoder;
    private final OperacaoService operations;

    @Override
    @Transactional
    public <T> T emTransacao(Function<Transacao, T> acao) {
        return acao.apply(new AcessoTransacional());
    }

    private final class AcessoTransacional implements Transacao {
        @Override
        public Conta bloquearConta(Long id) {
            var user = em.find(UsuarioEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            return user == null ? null : dto(user);
        }

        @Override
        public boolean vinculoMantido(Long funcionarioId, Long usuarioId) {
            var employee = em.find(RhFuncionarioEntity.class, funcionarioId);
            return employee != null && usuarioId.equals(employee.getUsuarioId());
        }

        @Override
        public boolean vinculadoAOutroFuncionario(Long funcionarioId, Long usuarioId) {
            var query = em.createQuery("select count(f) from RhFuncionarioEntity f where f.usuarioId=:u"
                + (funcionarioId == null ? "" : " and f.id<>:id"), Long.class).setParameter("u", usuarioId);
            if (funcionarioId != null) query.setParameter("id", funcionarioId);
            return query.getSingleResult() > 0;
        }

        @Override
        public String perfilDoAutor(Long autorId) {
            return operations.member(autorId).getPerfil();
        }

        @Override
        public boolean emailOcupado(String email) {
            return em.createQuery("select count(u) from UsuarioEntity u where lower(u.email)=:email", Long.class)
                .setParameter("email", email).getSingleResult() > 0;
        }

        @Override
        public Conta criarColaborador(Long empresaId, String nome, String email, String senhaInicial, String perfil, Long autorId) {
            var user = UsuarioEntity.builder().empresaId(empresaId).nome(nome).email(email).perfil(perfil)
                .ativo(true).senhaHash(encoder.encode(senhaInicial)).exigeTrocaSenha(true).build();
            em.persist(user);
            operations.audit("RH_CRIAR_ACESSO", "usuario", user.getId(), autorId);
            return dto(user);
        }

        @Override
        public Conta alterarPerfil(Long usuarioId, String perfil, Long autorId) {
            var user = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
            if (user == null) return null;
            user.setPerfil(perfil);
            user.setVersaoCredencial(user.getVersaoCredencial() + 1);
            operations.audit("RH_ATUALIZAR_PERFIL_ACESSO", "usuario", user.getId(), autorId);
            em.flush();
            return dto(user);
        }

        @Override
        public void desativar(Long id, Long autorId) {
            var user = em.find(UsuarioEntity.class, id);
            user.setAtivo(false);
            user.setVersaoCredencial(user.getVersaoCredencial() + 1);
            operations.audit("RH_DESATIVAR_ACESSO", "usuario", id, autorId);
        }
    }

    private static Conta dto(UsuarioEntity user) {
        return new Conta(user.getId(), user.getEmpresaId(), user.getPerfil(), Boolean.TRUE.equals(user.getAtivo()));
    }
}
