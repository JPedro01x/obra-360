package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DiagnosticoQualidadeDados;
import br.com.obra360.application.port.out.QualidadeDadosReadPort;

public class DiagnosticarQualidadeDados {
    private final QualidadeDadosReadPort diagnostico;

    public DiagnosticarQualidadeDados(QualidadeDadosReadPort diagnostico) {
        this.diagnostico = diagnostico;
    }

    public DiagnosticoQualidadeDados executar(long empresaId) {
        if (empresaId < 1) throw new IllegalArgumentException("Empresa inválida.");
        return diagnostico.diagnosticar(empresaId);
    }
}
