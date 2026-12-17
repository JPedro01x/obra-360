package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MedicaoFisicaAnexoConteudo;
import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;

import java.util.Optional;

public interface MedicaoFisicaAnexoPort {
    MedicaoFisicaAnexoResumo anexar(long empresaId, long usuarioId, long medicaoId, String nomeArquivo,
                                    String mime, byte[] conteudo, String sha256);

    Optional<MedicaoFisicaAnexoConteudo> baixar(long empresaId, long medicaoId, long anexoId);
}
