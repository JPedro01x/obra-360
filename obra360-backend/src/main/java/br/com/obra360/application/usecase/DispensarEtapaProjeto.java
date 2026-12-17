package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.DispensarEtapaProjetoPort;
import java.util.Set;

public final class DispensarEtapaProjeto {
    private static final Set<String> DISPENSAVEIS = Set.of("materiais", "planta2d", "cliente");
    private final DispensarEtapaProjetoPort etapas;

    public DispensarEtapaProjeto(DispensarEtapaProjetoPort etapas) {
        this.etapas = etapas;
    }

    public void executar(long empresaId, long projetoId, String etapa, String justificativa, long usuarioId) {
        if (!DISPENSAVEIS.contains(etapa)) {
            throw new IllegalArgumentException("Esta etapa é necessária e não pode ser dispensada.");
        }
        String reason = justificativa == null ? "" : justificativa.trim();
        if (reason.length() < 5 || reason.length() > 300) {
            throw new IllegalArgumentException("A justificativa deve conter entre 5 e 300 caracteres.");
        }
        etapas.dispensar(empresaId, projetoId, etapa, reason, usuarioId);
    }
}
