package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.RecursosHumanosConsultaException;
import br.com.obra360.application.port.out.RecursosHumanosConsultaPort;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConsultarRecursosHumanos {
    private static final Set<String> LISTS = Set.of("estrutura", "funcionarios", "ponto", "afastamentos", "beneficios", "folhas", "lancamentos", "treinamentos", "vagas", "candidatos");
    private static final Set<String> OPTIONS = Set.of("departamentos", "cargos", "funcionarios", "folhas", "vagas", "usuarios", "projetos", "equipes");
    private final RecursosHumanosConsultaPort port;
    public ConsultarRecursosHumanos(RecursosHumanosConsultaPort port) { this.port = port; }
    public RecursosHumanosConsultaPort.Page listar(long empresaId, String recurso, int pagina, int tamanho, Long funcionarioId, Long folhaId, String busca) {
        if (!LISTS.contains(recurso)) throw missing("Recurso RH não encontrado.");
        if (pagina < 0 || pagina > 100000 || tamanho < 1 || tamanho > 100) throw invalid("Página inválida.");
        return port.listar(empresaId, recurso, pagina, tamanho, funcionarioId, folhaId, busca == null ? "" : busca);
    }
    public Map<String, Object> detalhes(long empresaId, String recurso, long id) {
        if (!LISTS.contains(recurso)) throw missing("Recurso RH não encontrado.");
        return port.detalhes(empresaId, recurso, id);
    }
    public List<Map<String, Object>> opcoes(long empresaId, String recurso, String busca, Long departamentoId, Long projetoObraId) {
        if (!OPTIONS.contains(recurso)) throw missing("Opção RH não encontrada.");
        if (departamentoId != null && (!recurso.equals("cargos") || departamentoId < 1)) throw invalid("Filtro de departamento inválido.");
        if (projetoObraId != null && (!recurso.equals("equipes") || projetoObraId < 1)) throw invalid("Filtro de obra inválido.");
        if (busca != null && busca.length() > 100) throw invalid("Busca muito longa.");
        return port.opcoes(empresaId, recurso, busca == null ? "" : busca, departamentoId, projetoObraId);
    }
    public Map<String, Object> resumo(long empresaId) { return port.resumo(empresaId); }
    private RecursosHumanosConsultaException missing(String message) { return new RecursosHumanosConsultaException(RecursosHumanosConsultaException.Codigo.NAO_ENCONTRADO, message); }
    private RecursosHumanosConsultaException invalid(String message) { return new RecursosHumanosConsultaException(RecursosHumanosConsultaException.Codigo.INVALIDO, message); }
}
