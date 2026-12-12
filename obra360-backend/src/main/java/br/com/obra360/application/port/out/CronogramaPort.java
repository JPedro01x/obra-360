package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.function.Function;

public interface CronogramaPort {
    record Dados(String nomeEtapa, Integer ordemExecucao, LocalDate dataInicioPrevista, LocalDate dataFimPrevista) {}
    record Etapa(Long id, Long projetoObraId, String nomeEtapa, Integer ordemExecucao,
        LocalDate dataInicioPrevista, LocalDate dataFimPrevista, BigDecimal percentualExecutado, OffsetDateTime dataCriacao) {}

    interface Projeto {
        Long id();
        String nome();
        boolean ordemExiste(Integer ordem, Long excluirEtapaId);
        Etapa criar(Dados dados);
        void auditar(String acao, Long etapaId, Long autor);
        void notificar(Long autor, String chave, String mensagem);
    }

    interface EtapaBloqueada {
        Etapa etapa();
        Projeto projeto();
        boolean possuiMedicoes();
        Etapa editar(Dados dados);
        Etapa atualizarProgresso(BigDecimal percentual);
    }

    <T> T noProjeto(Long projetoId, Function<Projeto, T> acao);
    <T> T naEtapa(Long etapaId, Function<EtapaBloqueada, T> acao);
}
