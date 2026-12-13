package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface SessoesAcessoPort {
    record Sessao(String id, OffsetDateTime criadoEm, OffsetDateTime expiraEm) {}
    Optional<List<Sessao>> listarAtivas(Long usuarioId, OffsetDateTime agora, int limite);
    boolean revogar(Long usuarioId, String sessaoId, OffsetDateTime agora);
    boolean revogarTodas(Long usuarioId, OffsetDateTime agora);
}
