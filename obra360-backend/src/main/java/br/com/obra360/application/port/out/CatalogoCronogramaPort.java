package br.com.obra360.application.port.out;

import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import java.math.BigDecimal;
import java.util.List;

public interface CatalogoCronogramaPort {
    Etapa criar(Etapa etapa);
    List<Etapa> listar(Long projetoId);
    Etapa atualizarProgresso(Long etapaId, BigDecimal percentual);
}
