package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface ConfiguracaoProjetoPort {
    Map<String, Object> resumo(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes);
    List<Map<String, Object>> equipesDisponiveis(long empresaId, long projetoId);
    void copiarEquipe(long empresaId, long usuarioId, long projetoId, long equipeId);
    void adicionarMaterial(long empresaId, long usuarioId, long projetoId, MaterialPlanejado material);
    void editarMaterial(long empresaId, long usuarioId, long projetoId, long materialId, MaterialPlanejado material);
    void editarUnidadeCliente(long empresaId, long usuarioId, long projetoId, long acessoId, long unidadeId);
    String resolverCep(long empresaId, long projetoId, String cep);
    List<Map<String, Object>> buscarLojas(long empresaId, long projetoId, long materialId, String cep) throws java.io.IOException, InterruptedException;
    Map<String, Object> opcoes(long empresaId, long projetoId);
    int atribuir(long empresaId, long usuarioId, long projetoId, Long equipeId, List<FuncionarioAtribuicao> funcionarios, String motivo);
    void dispensar(long empresaId, long usuarioId, long projetoId, String etapa, String justificativa);

    record MaterialPlanejado(String nome, BigDecimal quantidade, String unidade) { }
    record FuncionarioAtribuicao(long funcionarioId, Long equipeId) { }
}
