package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CronogramaPort;
import br.com.obra360.application.port.out.CronogramaPort.Dados;
import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import br.com.obra360.application.service.PlanningDates;
import java.math.BigDecimal;
import java.util.List;

public record GerenciarCronograma(CronogramaPort port, PlanningDates dates) {
    private static final List<Integer> MARCOS = List.of(25, 50, 75, 100);

    public static final class Conflito extends RuntimeException {
        public Conflito(String mensagem) {
            super(mensagem);
        }
    }

    public Etapa criar(Long projetoId, Dados dados, Long autor) {
        return port.noProjeto(projetoId, projeto -> {
            if (projeto.ordemExiste(dados.ordemExecucao(), null)) throw ordemDuplicada();
            dates.newPeriod(dados.dataInicioPrevista(), dados.dataFimPrevista());
            var etapa = projeto.criar(normalizar(dados));
            projeto.auditar("CRIAR_ETAPA", etapa.id(), autor);
            projeto.notificar(autor, "cronograma:" + etapa.id() + ":criada",
                "Nova etapa no cronograma de " + projeto.nome() + ": " + etapa.nomeEtapa() + ".");
            return etapa;
        });
    }

    public Etapa editar(Long etapaId, Dados dados, Long autor) {
        return port.naEtapa(etapaId, acesso -> {
            var etapa = acesso.etapa();
            if (etapa.percentualExecutado().signum() > 0 || acesso.possuiMedicoes()) {
                throw new Conflito("Etapas com avanço ou medições vinculadas não podem ser editadas; preserve o histórico e cadastre uma nova etapa.");
            }
            dates.changedPeriod(dados.dataInicioPrevista(), dados.dataFimPrevista(), etapa.dataInicioPrevista(), etapa.dataFimPrevista());
            var projeto = acesso.projeto();
            if (projeto.ordemExiste(dados.ordemExecucao(), etapaId)) throw ordemDuplicada();
            var atualizada = acesso.editar(normalizar(dados));
            projeto.auditar("ATUALIZAR_ETAPA", etapaId, autor);
            return atualizada;
        });
    }

    public Etapa atualizarProgresso(Long etapaId, BigDecimal percentual, Long autor) {
        return port.naEtapa(etapaId, acesso -> {
            var etapa = acesso.etapa();
            var anterior = etapa.percentualExecutado();
            if (percentual.compareTo(anterior) < 0) {
                throw new Conflito("O avanço da etapa não pode regredir. Registre uma revisão antes de corrigir um percentual aprovado.");
            }
            var atualizada = acesso.atualizarProgresso(percentual);
            var projeto = acesso.projeto();
            projeto.auditar("ATUALIZAR_PROGRESSO", etapaId, autor);
            for (int marco : MARCOS) {
                var limite = BigDecimal.valueOf(marco);
                if (anterior.compareTo(limite) < 0 && percentual.compareTo(limite) >= 0) {
                    projeto.notificar(autor, "cronograma:" + etapaId + ":marco:" + marco,
                        "Etapa " + etapa.nomeEtapa() + " do projeto " + projeto.nome() + " atingiu " + marco + "%.");
                }
            }
            return atualizada;
        });
    }

    private static Dados normalizar(Dados dados) {
        return new Dados(dados.nomeEtapa().trim(), dados.ordemExecucao(), dados.dataInicioPrevista(), dados.dataFimPrevista());
    }

    private static Conflito ordemDuplicada() {
        return new Conflito("Já existe uma etapa com esta ordem neste empreendimento.");
    }
}
