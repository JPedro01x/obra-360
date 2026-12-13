package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface PortalColaboradorPort {
    record Perfil(String nome, String matricula, String situacao, LocalDate admissao,
                  String departamento, String cargo, Integer jornadaSemanalMinutos) {}
    record Ponto(LocalDate data, LocalTime entrada, LocalTime saidaIntervalo,
                 LocalTime retornoIntervalo, LocalTime saida, Integer minutosTrabalhados,
                 String observacao, String situacao) {}
    record PaginaPontos(List<Ponto> items, long total, int page, int size) {}
    record Folha(Long id, String competencia, String situacao) {}
    record Lancamento(String codigo, String descricao, String natureza, BigDecimal valor) {}
    record Demonstrativo(String competencia, String situacao, BigDecimal proventos,
                         BigDecimal descontos, BigDecimal liquido, List<Lancamento> lancamentos) {}

    Optional<Perfil> consultarPerfil(Long empresaId, Long usuarioId);
    PaginaPontos listarPontos(Long empresaId, Long usuarioId, int page, int size);
    List<Folha> listarFolhas(Long empresaId, Long usuarioId, int limit);
    Optional<Demonstrativo> consultarDemonstrativo(Long empresaId, Long usuarioId, Long folhaId);
}
