package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.CronogramaPort;
import br.com.obra360.application.service.NotificacaoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.EtapaCronogramaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
@RequiredArgsConstructor
public class CronogramaJpaAdapter implements CronogramaPort {
    private static final Set<String> DESTINATARIOS = Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO", "MESTRE_OBRA");
    private final EntityManager em;
    private final OperacaoService operacao;
    private final NotificacaoService notificacoes;

    @Override
    @Transactional
    public <T> T noProjeto(Long projetoId, Function<Projeto, T> acao) {
        var projeto = operacao.project(projetoId);
        return acao.apply(new ProjetoAcesso(projeto.getId(), projeto.getNome()));
    }

    @Override
    @Transactional
    public <T> T naEtapa(Long id, Function<EtapaBloqueada, T> acao) {
        var row = em.find(EtapaCronogramaEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var projeto = operacao.project(row.getProjetoObraId());
        var acesso = new ProjetoAcesso(projeto.getId(), projeto.getNome());
        return acao.apply(new EtapaBloqueada() {
            @Override public Etapa etapa() { return dados(row); }
            @Override public Projeto projeto() { return acesso; }

            @Override
            public boolean possuiMedicoes() {
                return em.createQuery("select count(m) from MedicaoFisicaEntity m where m.etapaCronogramaId=:stage", Long.class)
                    .setParameter("stage", id).getSingleResult() > 0;
            }

            @Override
            public Etapa editar(Dados input) {
                aplicarDados(row, input);
                return dados(row);
            }

            @Override
            public Etapa atualizarProgresso(BigDecimal percentual) {
                row.setPercentualExecutado(percentual);
                return dados(row);
            }
        });
    }

    private final class ProjetoAcesso implements Projeto {
        private final Long id;
        private final String nome;

        private ProjetoAcesso(Long id, String nome) {
            this.id = id;
            this.nome = nome;
        }

        @Override public Long id() { return id; }
        @Override public String nome() { return nome; }

        @Override
        public boolean ordemExiste(Integer ordem, Long excluirEtapaId) {
            String jpql = "select count(e) from EtapaCronogramaEntity e where e.projetoObraId=:projeto and e.ordemExecucao=:ordem";
            if (excluirEtapaId != null) jpql += " and e.id<>:excluir";
            var query = em.createQuery(jpql, Long.class).setParameter("projeto", id).setParameter("ordem", ordem);
            if (excluirEtapaId != null) query.setParameter("excluir", excluirEtapaId);
            return query.getSingleResult() > 0;
        }

        @Override
        public Etapa criar(Dados input) {
            var row = EtapaCronogramaEntity.builder().projetoObraId(id).percentualExecutado(BigDecimal.ZERO).build();
            aplicarDados(row, input);
            em.persist(row);
            return dados(row);
        }

        @Override
        public void auditar(String acao, Long etapaId, Long autor) {
            operacao.audit(acao, "etapa_cronograma", etapaId, autor);
        }

        @Override
        public void notificar(Long autor, String chave, String mensagem) {
            notificacoes.notifyProject(id, autor, chave, mensagem, DESTINATARIOS);
        }
    }

    private static void aplicarDados(EtapaCronogramaEntity row, Dados input) {
        row.setNomeEtapa(input.nomeEtapa());
        row.setOrdemExecucao(input.ordemExecucao());
        row.setDataInicioPrevista(input.dataInicioPrevista());
        row.setDataFimPrevista(input.dataFimPrevista());
    }

    static Etapa dados(EtapaCronogramaEntity row) {
        return new Etapa(row.getId(), row.getProjetoObraId(), row.getNomeEtapa(), row.getOrdemExecucao(),
            row.getDataInicioPrevista(), row.getDataFimPrevista(), row.getPercentualExecutado(), row.getDataCriacao());
    }
}
