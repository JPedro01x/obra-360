package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ConfiguracaoProjetoException;
import br.com.obra360.application.port.out.ConfiguracaoProjetoPort;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GerenciarConfiguracaoProjeto {
    private static final Set<String> ETAPAS_DISPENSAVEIS = Set.of("materiais", "planta2d", "cliente");
    private final ConfiguracaoProjetoPort port;
    public GerenciarConfiguracaoProjeto(ConfiguracaoProjetoPort port) { this.port = port; }
    public Map<String, Object> resumo(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes) { return port.resumo(empresaId, projetoId, incluirModelos, incluirClientes); }
    public List<Map<String, Object>> equipesDisponiveis(long empresaId, long projetoId) { return port.equipesDisponiveis(empresaId, projetoId); }
    public void copiarEquipe(long empresaId, long usuarioId, long projetoId, long equipeId) { port.copiarEquipe(empresaId, usuarioId, projetoId, equipeId); }
    public void adicionarMaterial(long empresaId, long usuarioId, long projetoId, ConfiguracaoProjetoPort.MaterialPlanejado material) { port.adicionarMaterial(empresaId, usuarioId, projetoId, material); }
    public void editarMaterial(long empresaId, long usuarioId, long projetoId, long materialId, ConfiguracaoProjetoPort.MaterialPlanejado material) { port.editarMaterial(empresaId, usuarioId, projetoId, materialId, material); }
    public void editarUnidadeCliente(long empresaId, long usuarioId, long projetoId, long acessoId, long unidadeId) { port.editarUnidadeCliente(empresaId, usuarioId, projetoId, acessoId, unidadeId); }
    public String resolverCep(long empresaId, long projetoId, String cep) { return port.resolverCep(empresaId, projetoId, cep); }
    public List<Map<String, Object>> buscarLojas(long empresaId, long projetoId, long materialId, String cep) throws java.io.IOException, InterruptedException { return port.buscarLojas(empresaId, projetoId, materialId, cep); }
    public Map<String, Object> opcoes(long empresaId, long projetoId) { return port.opcoes(empresaId, projetoId); }
    public Map<String, Object> atribuir(long empresaId, long usuarioId, long projetoId, Long equipeId,
            List<ConfiguracaoProjetoPort.FuncionarioAtribuicao> funcionarios, String motivo) {
        if (funcionarios == null || funcionarios.isEmpty() || funcionarios.size() > 500) throw invalid("Informe até 500 funcionários.");
        Set<Long> ids = new HashSet<>();
        for (var item : funcionarios) if (item == null || !ids.add(item.funcionarioId())) throw invalid("Funcionário repetido na lista.");
        return Map.of("vinculados", port.atribuir(empresaId, usuarioId, projetoId, equipeId, List.copyOf(funcionarios), motivo));
    }
    public Map<String, Object> dispensar(long empresaId, long usuarioId, long projetoId, String etapa, String justificativa) {
        if (!ETAPAS_DISPENSAVEIS.contains(etapa)) throw invalid("Esta etapa é necessária e não pode ser dispensada.");
        port.dispensar(empresaId, usuarioId, projetoId, etapa, justificativa);
        return Map.of("etapa", etapa, "status", "NAO_SE_APLICA");
    }
    private ConfiguracaoProjetoException invalid(String message) { return new ConfiguracaoProjetoException(ConfiguracaoProjetoException.Codigo.INVALIDO, message); }
}
