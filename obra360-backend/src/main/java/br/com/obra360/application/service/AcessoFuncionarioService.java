package br.com.obra360.application.service;

import br.com.obra360.application.port.out.AcessoFuncionarioPort;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;

public final class AcessoFuncionarioService {
    private static final Set<String> PERFIS_EXTERNOS = Set.of("CLIENTE", "FORNECEDOR", "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR");
    private final AcessoFuncionarioPort port;
    private final LicencaService licenses;
    private final SecureRandom random = new SecureRandom();

    public AcessoFuncionarioService(AcessoFuncionarioPort port, LicencaService licenses) {
        this.port = port;
        this.licenses = licenses;
    }

    public enum Codigo { INVALIDO, NAO_ENCONTRADO, PROIBIDO, CONFLITO }

    public static final class Falha extends RuntimeException {
        private final Codigo codigo;

        public Falha(Codigo codigo, String message) {
            super(message);
            this.codigo = codigo;
        }

        public Codigo codigo() { return codigo; }
    }

    public record InitialAccess(Long usuarioId, String email, String senha, String perfil) {
        @Override public String toString() { return "InitialAccess[usuarioId=" + usuarioId + "]"; }
    }

    public record Provision(Long usuarioId, InitialAccess initial) {}

    public Provision provision(Long empresaId, Long existingId, Long employeeId, String name, String email, Long actor) {
        return port.emTransacao(tx -> {
            if (existingId != null) {
                var user = tx.bloquearConta(existingId);
                boolean retained = employeeId != null && tx.vinculoMantido(employeeId, existingId);
                if (user == null || !empresaId.equals(user.empresaId()) || (!retained && !user.ativa()))
                    throw new Falha(Codigo.NAO_ENCONTRADO, "Conta ativa não encontrada nesta empresa.");
                String adminRole = tx.perfilDoAutor(actor);
                if (!retained && !"SUPER_ADMIN".equals(adminRole) && !"COLABORADOR".equals(user.perfil()))
                    throw new Falha(Codigo.PROIBIDO, "Somente o administrador pode vincular contas com acesso de gestão.");
                if (PERFIS_EXTERNOS.contains(user.perfil()))
                    throw new Falha(Codigo.INVALIDO, "Vincule uma conta interna ao funcionário.");
                if (tx.vinculadoAOutroFuncionario(employeeId, existingId))
                    throw new Falha(Codigo.CONFLITO, "Esta conta já está vinculada a outro funcionário.");
                return new Provision(user.id(), null);
            }

            if (email == null || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
                throw new Falha(Codigo.INVALIDO, "Informe o e-mail do funcionário para criar o login.");
            String login = email.trim().toLowerCase(Locale.ROOT);
            licenses.user(empresaId, false);
            if (tx.emailOcupado(login))
                throw new Falha(Codigo.CONFLITO, "E-mail já utilizado. Vincule a conta existente ou informe outro e-mail.");
            byte[] bytes = new byte[18];
            random.nextBytes(bytes);
            String password = "Aa1!" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            String nome = name.trim();
            var user = tx.criarColaborador(empresaId, nome.substring(0, Math.min(nome.length(), 100)), login, password, actor);
            return new Provision(user.id(), new InitialAccess(user.id(), login, password, user.perfil()));
        });
    }

    public void deactivate(Long empresaId, Long usuarioId, Long actor) {
        if (usuarioId == null) return;
        port.emTransacao(tx -> {
            var user = tx.bloquearConta(usuarioId);
            if (user == null || !empresaId.equals(user.empresaId()))
                throw new Falha(Codigo.CONFLITO, "Vínculo de acesso inconsistente.");
            if (actor.equals(user.id()))
                throw new Falha(Codigo.CONFLITO, "Outro administrador deve registrar seu desligamento.");
            if (!"COLABORADOR".equals(user.perfil()) && !"SUPER_ADMIN".equals(tx.perfilDoAutor(actor)))
                throw new Falha(Codigo.PROIBIDO, "O administrador deve desligar funcionários com acesso de gestão.");
            tx.desativar(user.id(), actor);
            return null;
        });
    }
}
