package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ExportacaoEmpresaException;
import br.com.obra360.application.port.out.ExportacaoEmpresaPort;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class GerenciarExportacaoEmpresa {
    private final ExportacaoEmpresaPort port;

    public GerenciarExportacaoEmpresa(ExportacaoEmpresaPort port) { this.port = port; }

    public byte[] exportarAgora(Long empresaId, Long usuarioId, String senha, String ip) throws IOException {
        verificar(usuarioId, senha, ip);
        var bytes = port.exportarAgora(empresaId);
        port.auditarExportacao(empresaId, usuarioId);
        return bytes;
    }

    public ExportacaoEmpresaPort.Job iniciar(Long empresaId, Long usuarioId, String senha, String ip) {
        verificar(usuarioId, senha, ip);
        return port.iniciar(empresaId, usuarioId);
    }

    public List<ExportacaoEmpresaPort.Job> listar(Long empresaId) { return port.listar(empresaId); }

    public Path baixar(String id, Long empresaId, Long usuarioId) { return port.baixar(id, empresaId, usuarioId); }

    private void verificar(Long usuarioId, String senha, String ip) {
        var result = port.verificarSenha(usuarioId, senha, ip);
        if (result == ExportacaoEmpresaPort.Verificacao.IP_BLOQUEADO)
            throw new ExportacaoEmpresaException(ExportacaoEmpresaException.Codigo.IP_BLOQUEADO, "Muitas tentativas. Aguarde antes de tentar novamente.");
        if (result != ExportacaoEmpresaPort.Verificacao.AUTORIZADO)
            throw new ExportacaoEmpresaException(ExportacaoEmpresaException.Codigo.CREDENCIAIS_INVALIDAS, "Confira sua senha.");
    }
}
