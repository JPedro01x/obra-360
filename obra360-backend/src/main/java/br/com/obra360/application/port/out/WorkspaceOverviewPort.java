package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface WorkspaceOverviewPort {
    Summary resumo(long empresaId);
    List<Engenheiro> engenheiros(long empresaId);
    Map<String, Object> sessao(long usuarioId, long empresaId);

    record Summary(long ordensAbertas, long ordensAtrasadas, long materiaisAbaixoMinimo, BigDecimal custoConsumido) { }
    record Engenheiro(long id, String nome) { }
}
