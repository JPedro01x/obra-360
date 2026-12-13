package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PreparacaoTrabalhistaPort {
    record Lancamento(String matricula, String nome, String competencia, String codigo,
                      String descricao, String natureza, BigDecimal valor) {}
    long contarFuncionariosAtivos(Long empresaId);
    Optional<String> situacaoFolha(Long empresaId, Long folhaId);
    List<Lancamento> listarLancamentos(Long empresaId, Long folhaId, int limite);
    void registrarExportacao(Long folhaId, Long usuarioId);
}
