package br.com.obra360.application.port.out;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public interface RhDossiePort {
    Page<Document> documentos(long empresaId, Long usuarioId, Long funcionarioId, int page, int size, boolean incluirArquivados);
    Document enviar(long empresaId, long usuarioId, Upload upload);
    Download baixar(long empresaId, long usuarioId, long documentoId);
    Document arquivar(long empresaId, long usuarioId, long documentoId, boolean arquivado, long versao);
    Page<Map<String, Object>> historico(long empresaId, Long usuarioId, Long funcionarioId, int page, int size);

    record Upload(long funcionarioId, String titulo, String categoria, Long documentoAnteriorId,
                  LocalDate dataValidade, String nomeArquivo, String tipoArquivo, byte[] conteudo,
                  String sha256) { }
    record Document(Long id, Long empresaId, OffsetDateTime criadoEm, long versao, Long funcionarioId,
                    Long usuarioId, String grupo, Integer numeroVersao, Long documentoAnteriorId,
                    String titulo, String categoria, String nomeArquivo, String tipoArquivo,
                    Long tamanho, String sha256, LocalDate dataValidade, Boolean arquivado) { }
    record Download(String nomeArquivo, byte[] conteudo) { }
    record Page<T>(List<T> items, long total, int page, int size) { }
}
