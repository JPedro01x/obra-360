package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.List;

public interface ConvitesPort {
    record Convite(String id, String email, String perfil, OffsetDateTime expiraEm,
                   boolean usado, boolean revogado) {}
    record Novo(String id, Long empresaId, String email, String perfil, String tokenHash,
                OffsetDateTime criadoEm, OffsetDateTime expiraEm, Long usuarioCriadorId) {}
    enum Criacao { CRIADO, EMAIL_INDISPONIVEL, CONVITE_ATIVO, LIMITE_ATINGIDO }
    enum Aceite { ACEITO, INVALIDO }

    List<Convite> listar(Long empresaId);
    Criacao criar(Novo convite);
    boolean revogar(String conviteId, Long empresaId, Long usuarioId);
    Aceite aceitar(String tokenHash, String nome, String senha, OffsetDateTime agora);
}
