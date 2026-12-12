package br.com.obra360.application.service;

import br.com.obra360.application.port.out.RhHistoricoPort;
import br.com.obra360.application.port.out.RhHistoricoPort.Evento;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record RhHistoricoService(RhHistoricoPort port) {
    private static final Set<String> FUNCTIONAL = Set.of("salarioBase", "departamentoId", "cargoId",
        "projetoObraId", "equipeId", "jornadaSemanalMinutos", "vinculo");

    public record Funcionario(Long id, Long empresaId, String matricula, String nome, BigDecimal salarioBase,
        String vinculo, String situacao, LocalDate admissao, LocalDate desligamento, Long departamentoId,
        Long cargoId, Long projetoObraId, Long equipeId, Long usuarioId, Integer jornadaSemanalMinutos) {}

    public static final class MotivoObrigatorio extends RuntimeException {
        public MotivoObrigatorio() {
            super("Informe o motivo da alteração salarial, de vínculo, jornada, cargo ou alocação.");
        }
    }

    public Map<String, Object> snapshot(Funcionario f) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("matricula", f.matricula());
        state.put("nome", f.nome());
        state.put("salarioBase", f.salarioBase() == null ? null : f.salarioBase().setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        state.put("vinculo", f.vinculo());
        state.put("situacao", f.situacao());
        state.put("admissao", f.admissao() == null ? null : f.admissao().toString());
        state.put("desligamento", f.desligamento() == null ? null : f.desligamento().toString());
        state.put("departamentoId", f.departamentoId());
        state.put("cargoId", f.cargoId());
        state.put("projetoObraId", f.projetoObraId());
        state.put("equipeId", f.equipeId());
        state.put("usuarioId", f.usuarioId());
        state.put("jornadaSemanalMinutos", f.jornadaSemanalMinutos());
        state.put("departamento", port.estrutura(f.departamentoId()));
        state.put("cargo", port.estrutura(f.cargoId()));
        state.put("obra", port.projeto(f.projetoObraId()));
        state.put("equipe", port.equipe(f.equipeId()));
        return state;
    }

    public void record(Funcionario f, Map<String, Object> before, Long actor, String reason) {
        var after = snapshot(f);
        if (before == null) {
            port.registrar(new Evento(f.empresaId(), f.id(), actor, "ADMISSAO", "Cadastro de admissão registrado",
                f.admissao(), null, after, List.of()));
            return;
        }
        var changed = after.keySet().stream().filter(key -> !Objects.equals(before.get(key), after.get(key))).toList();
        if (changed.isEmpty()) return;
        boolean reasonMissing = reason == null || reason.isBlank();
        if (reasonMissing && changed.stream().anyMatch(FUNCTIONAL::contains)) throw new MotivoObrigatorio();
        if (!port.temHistorico(f.empresaId(), f.id())) {
            port.registrar(new Evento(f.empresaId(), f.id(), actor, "BASE_INICIAL",
                "Situação observada antes da primeira alteração rastreada; histórico anterior indisponível",
                LocalDate.now(), null, before, List.of()));
        }
        boolean termination = "DESLIGADO".equals(f.situacao()) && !Objects.equals(before.get("situacao"), after.get("situacao"));
        port.registrar(new Evento(f.empresaId(), f.id(), actor, termination ? "DESLIGAMENTO" : "ALTERACAO",
            reasonMissing ? "Atualização cadastral" : reason.trim(),
            termination ? f.desligamento() : LocalDate.now(), before, after, changed));
    }
}
