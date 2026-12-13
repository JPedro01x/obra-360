package br.com.obra360.application.service;

import br.com.obra360.application.port.out.AcessoFuncionarioPort;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

public final class AcessoFuncionarioService {
    private static final Set<String> PERFIS_EXTERNOS = Set.of("CLIENTE", "FORNECEDOR", "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR");
    private static final Set<String> PERFIS_FUNCIONARIO = Set.of("COLABORADOR", "RH", "GERENTE_OBRA", "ENGENHEIRO",
            "ARQUITETO", "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "INCORPORADOR");
    private final AcessoFuncionarioPort port;
    private final LicencaService licenses;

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

    public record InitialAccess(Long usuarioId, String email, String perfil) {
        @Override public String toString() { return "InitialAccess[usuarioId=" + usuarioId + "]"; }
    }

    public record Provision(Long usuarioId, InitialAccess initial) {}

    public Provision provision(Long empresaId, Long existingId, Long employeeId, String name, String email,
                               String initialPassword, String requestedProfile, Long actor) {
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
                String profile = requestedProfile == null || requestedProfile.isBlank() ? user.perfil() : requestedProfile;
                if (!PERFIS_FUNCIONARIO.contains(profile))
                    throw new Falha(Codigo.INVALIDO, "Perfil de acesso inválido para funcionário.");
                if (!profile.equals(user.perfil())) {
                    if (actor.equals(existingId))
                        throw new Falha(Codigo.CONFLITO, "Outro super administrador deve alterar o perfil desta conta.");
                    if (!"SUPER_ADMIN".equals(adminRole))
                        throw new Falha(Codigo.PROIBIDO, "Somente o super administrador pode alterar o perfil de acesso.");
                    user = tx.alterarPerfil(existingId, profile, actor);
                }
                return new Provision(user.id(), null);
            }

            if (email == null || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
                throw new Falha(Codigo.INVALIDO, "Informe o e-mail do funcionário para criar o login.");
            String profile = requestedProfile == null || requestedProfile.isBlank() ? "COLABORADOR" : requestedProfile;
            if (!PERFIS_FUNCIONARIO.contains(profile))
                throw new Falha(Codigo.INVALIDO, "Perfil de acesso inválido para funcionário.");
            String actorProfile = tx.perfilDoAutor(actor);
            if (!"COLABORADOR".equals(profile) && !"SUPER_ADMIN".equals(actorProfile))
                throw new Falha(Codigo.PROIBIDO, "Somente o super administrador pode conceder um perfil de gestão ao criar o acesso.");
            String login = email.trim().toLowerCase(Locale.ROOT);
            if (initialPassword == null || initialPassword.length() < 12
                || initialPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new Falha(Codigo.INVALIDO, "Informe uma senha inicial com pelo menos 12 caracteres e até 72 bytes.");
            }
            licenses.user(empresaId, false);
            if (tx.emailOcupado(login))
                throw new Falha(Codigo.CONFLITO, "E-mail já utilizado. Vincule a conta existente ou informe outro e-mail.");
            String nome = name.trim();
            var user = tx.criarColaborador(empresaId, nome.substring(0, Math.min(nome.length(), 100)), login,
                    initialPassword, profile, actor);
            return new Provision(user.id(), new InitialAccess(user.id(), login, user.perfil()));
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
