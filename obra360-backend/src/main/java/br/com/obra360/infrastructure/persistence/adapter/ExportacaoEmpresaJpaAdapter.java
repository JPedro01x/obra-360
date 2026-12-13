package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ExportacaoEmpresaPort;
import br.com.obra360.application.service.ExportacaoAsyncService;
import br.com.obra360.application.service.ExportacaoEmpresaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.ExportacaoJobEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.BruteForceProtectionService;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ExportacaoEmpresaJpaAdapter implements ExportacaoEmpresaPort {
    private final EntityManager em;
    private final PasswordEncoder encoder;
    private final BruteForceProtectionService bruteForce;
    private final ExportacaoEmpresaService exporter;
    private final ExportacaoAsyncService jobs;
    private final OperacaoService operations;

    @Override
    public Verificacao verificarSenha(Long usuarioId, String senha, String ip) {
        if (bruteForce.isIpBloqueado(ip)) return Verificacao.IP_BLOQUEADO;
        var user = em.find(UsuarioEntity.class, usuarioId);
        if (user != null && encoder.matches(senha, user.getSenhaHash())) return Verificacao.AUTORIZADO;
        bruteForce.registrarFalhaLogin(ip);
        return Verificacao.SENHA_INVALIDA;
    }

    @Override
    public byte[] exportarAgora(Long empresaId) throws IOException { return exporter.export(empresaId); }

    @Override
    public void auditarExportacao(Long empresaId, Long usuarioId) {
        operations.audit("EXPORTAR_EMPRESA", "empresa", empresaId, usuarioId);
    }

    @Override
    public Job iniciar(Long empresaId, Long usuarioId) { return job(jobs.start(empresaId, usuarioId)); }

    @Override
    public List<Job> listar(Long empresaId) {
        if (!empresaId.equals(TenantContext.getCurrentTenant())) return List.of();
        return jobs.list().stream().map(ExportacaoEmpresaJpaAdapter::job).toList();
    }

    @Override
    public Path baixar(String id, Long empresaId, Long usuarioId) { return jobs.download(id, empresaId, usuarioId); }

    private static Job job(ExportacaoJobEntity entity) {
        return new Job(entity.getId(), entity.getEmpresaId(), entity.getUsuarioId(), entity.getSituacao(),
                entity.getCriadoEm(), entity.getExpiraEm(), entity.getMensagem(), entity.getTamanho(),
                entity.getTentativas(), entity.getProximaTentativaEm());
    }
}
