package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DiagnosticoQualidadeDados;

public interface QualidadeDadosReadPort {
    DiagnosticoQualidadeDados diagnosticar(long empresaId);
}
