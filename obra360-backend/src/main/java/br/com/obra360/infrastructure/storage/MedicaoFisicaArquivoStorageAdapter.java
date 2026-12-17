package br.com.obra360.infrastructure.storage;

import br.com.obra360.application.port.out.MedicaoFisicaArquivoStoragePort;
import br.com.obra360.application.port.out.ArquivoPrivadoPort;
import br.com.obra360.infrastructure.security.TenantContext;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class MedicaoFisicaArquivoStorageAdapter implements MedicaoFisicaArquivoStoragePort {
    private final ArquivoPrivadoPort storage;

    public MedicaoFisicaArquivoStorageAdapter(ArquivoPrivadoPort storage) {
        this.storage = storage;
    }

    @Override
    public String armazenar(long empresaId, byte[] conteudo) throws Exception {
        validarTenant(empresaId);
        return storage.put(conteudo);
    }

    @Override
    public byte[] carregar(long empresaId, String chave) throws Exception {
        validarTenant(empresaId);
        return storage.read(chave);
    }

    private void validarTenant(long empresaId) {
        if (!Objects.equals(TenantContext.getCurrentTenant(), empresaId))
            throw new IllegalStateException("O tenant do armazenamento não corresponde ao da requisição.");
    }
}
