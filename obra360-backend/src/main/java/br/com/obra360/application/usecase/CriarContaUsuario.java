package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NovaContaUsuario;
import br.com.obra360.application.model.UsuarioContaCriada;
import br.com.obra360.application.port.out.CriarContaUsuarioPort;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;

public class CriarContaUsuario {
    private static final Set<String> PERFIS_PERMITIDOS = Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO",
        "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "ARQUITETO", "INCORPORADOR", "CLIENTE",
        "FORNECEDOR", "LOCADOR_MAQUINAS", "CORRETOR", "INVESTIDOR", "COLABORADOR");
    private final CriarContaUsuarioPort criarConta;

    public CriarContaUsuario(CriarContaUsuarioPort criarConta) {
        this.criarConta = criarConta;
    }

    public Optional<UsuarioContaCriada> executar(long empresaId, long atorId, NovaContaUsuario conta) {
        if (conta.nome() == null || conta.nome().isBlank() || conta.email() == null ||
            !conta.email().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || conta.senhaInicial() == null ||
            conta.senhaInicial().length() < 12 || conta.senhaInicial().getBytes(StandardCharsets.UTF_8).length > 72 ||
            conta.perfil() == null || !PERFIS_PERMITIDOS.contains(conta.perfil())) return Optional.empty();
        return Optional.of(criarConta.criar(empresaId, atorId, conta));
    }
}
