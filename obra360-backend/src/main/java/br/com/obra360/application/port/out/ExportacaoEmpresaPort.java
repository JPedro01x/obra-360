package br.com.obra360.application.port.out;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;

public interface ExportacaoEmpresaPort {
    enum Verificacao { AUTORIZADO, SENHA_INVALIDA, IP_BLOQUEADO }
    record Job(String id, Long empresaId, Long usuarioId, String situacao, OffsetDateTime criadoEm,
               OffsetDateTime expiraEm, String mensagem, long tamanho, int tentativas,
               OffsetDateTime proximaTentativaEm) {}
    Verificacao verificarSenha(Long usuarioId, String senha, String ip);
    byte[] exportarAgora(Long empresaId) throws IOException;
    void auditarExportacao(Long empresaId, Long usuarioId);
    Job iniciar(Long empresaId, Long usuarioId);
    List<Job> listar(Long empresaId);
    Path baixar(String id, Long empresaId, Long usuarioId);
}
