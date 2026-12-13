package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MedicaoFisicaPage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public interface GerenciarMedicoesFisicasPort {
    List<Evento> historico(long empresaId, long medicaoId);
    List<Anexo> anexos(long empresaId, long medicaoId);
    Anexo anexar(long empresaId, long usuarioId, long medicaoId, String nome, String mime, byte[] conteudo, String sha256);
    Arquivo baixarAnexo(long empresaId, long medicaoId, long anexoId);
    Medicao criar(long empresaId, long usuarioId, NovaMedicao comando);
    Medicao atualizar(long empresaId, long usuarioId, long medicaoId, EdicaoMedicao comando);
    Medicao aprovar(long empresaId, long usuarioId, long medicaoId);
    Medicao liberar(long empresaId, long usuarioId, long medicaoId);

    record NovaMedicao(long projetoId, long etapaId, LocalDate competencia, String descricao,
                       BigDecimal quantidade, String unidade, BigDecimal percentualMedido, BigDecimal valorMedido) { }
    record EdicaoMedicao(String descricao, BigDecimal quantidade, String unidade,
                         BigDecimal percentualMedido, BigDecimal valorMedido) { }
    record Medicao(Long id, Long empresaId, Long projetoObraId, Long etapaCronogramaId, LocalDate competencia,
                   String descricao, BigDecimal quantidade, String unidade, BigDecimal percentualAnterior,
                   BigDecimal percentualMedido, BigDecimal valorMedido, String status, Long criadoPor,
                   Long aprovadoPor, Long liberadoPor, OffsetDateTime criadoEm, OffsetDateTime atualizadoEm) { }
    record Evento(long id, long usuarioId, String usuario, String acao, String statusAnterior, String statusNovo, String ocorridoEm) { }
    record Anexo(long id, String nomeArquivo, String mime, long tamanho, String sha256, long usuarioId, String criadoEm) { }
    record Arquivo(String nomeArquivo, String mime, String sha256, byte[] conteudo) { }
}
