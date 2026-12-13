package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ContaException;
import br.com.obra360.application.port.out.ContaPort;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

public class GerenciarConta {
    private static final Set<String> PERFIS = Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO", "ARQUITETO",
            "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "INCORPORADOR", "CLIENTE", "FORNECEDOR",
            "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR", "COLABORADOR");
    private final ContaPort port;
    public GerenciarConta(ContaPort port) { this.port = port; }

    public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        if (novaSenha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ContaException(ContaException.Codigo.INVALIDO, "Senha excede o limite em bytes.");
        switch (port.alterarSenha(usuarioId, senhaAtual, novaSenha)) {
            case USUARIO_AUSENTE -> throw new ContaException(ContaException.Codigo.NAO_ENCONTRADO, "Usuário não encontrado.");
            case ATUAL_INCORRETA -> throw new ContaException(ContaException.Codigo.INVALIDO, "Senha atual incorreta.");
            case REPETIDA -> throw new ContaException(ContaException.Codigo.INVALIDO, "Escolha uma senha diferente da atual.");
            case ALTERADA -> { }
        }
    }

    public ContaPort.Usuario atualizarUsuario(Long empresaId, Long usuarioId, Long autorId, String nome,
                                               String email, String perfil, boolean ativo, String novaSenha,
                                               Boolean googleLoginAutorizado) {
        if (!PERFIS.contains(perfil)) throw new ContaException(ContaException.Codigo.INVALIDO, "Perfil inválido.");
        if (novaSenha != null && !novaSenha.isBlank()
                && (novaSenha.length() < 12 || novaSenha.getBytes(StandardCharsets.UTF_8).length > 72))
            throw new ContaException(ContaException.Codigo.INVALIDO, "A nova senha deve ter ao menos 12 caracteres e no máximo 72 bytes.");
        var result = port.atualizarUsuario(empresaId, usuarioId, autorId, nome.trim(), email.trim().toLowerCase(Locale.ROOT),
                perfil, ativo, novaSenha, googleLoginAutorizado);
        if (result.status() == ContaPort.Atualizacao.NAO_ENCONTRADO)
            throw new ContaException(ContaException.Codigo.NAO_ENCONTRADO, "Usuário não encontrado.");
        if (result.status() == ContaPort.Atualizacao.AUTOPROTECAO)
            throw new ContaException(ContaException.Codigo.CONFLITO, "Não é possível remover seu próprio acesso administrativo.");
        return result.usuario();
    }
}
