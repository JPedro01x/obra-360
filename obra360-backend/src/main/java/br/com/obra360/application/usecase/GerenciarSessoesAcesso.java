package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.SessoesAcessoException;
import br.com.obra360.application.port.out.SessoesAcessoPort;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class GerenciarSessoesAcesso {
    public record SessaoVisivel(String id, OffsetDateTime criadoEm, OffsetDateTime expiraEm, boolean atual) {}
    private final SessoesAcessoPort port;

    public GerenciarSessoesAcesso(SessoesAcessoPort port) {
        this.port = port;
    }

    public List<SessaoVisivel> listar(Long usuarioId, String sessaoAtual) {
        var listagem = port.listarAtivas(usuarioId, OffsetDateTime.now(), 100)
                .orElseThrow(() -> new SessoesAcessoException(SessoesAcessoException.Codigo.NAO_ENCONTRADA, "Conta não encontrada."));
        return listagem.stream()
                .map(sessao -> new SessaoVisivel(sessao.id(), sessao.criadoEm(), sessao.expiraEm(), sessao.id().equals(sessaoAtual)))
                .toList();
    }

    public void revogar(Long usuarioId, String sessaoId) {
        if (!port.revogar(usuarioId, sessaoId, OffsetDateTime.now()))
            throw new SessoesAcessoException(SessoesAcessoException.Codigo.NAO_ENCONTRADA, "Sessão não encontrada.");
    }

    public void revogarTodas(Long usuarioId) {
        if (!port.revogarTodas(usuarioId, OffsetDateTime.now()))
            throw new SessoesAcessoException(SessoesAcessoException.Codigo.NAO_ENCONTRADA, "Conta não encontrada.");
    }
}
