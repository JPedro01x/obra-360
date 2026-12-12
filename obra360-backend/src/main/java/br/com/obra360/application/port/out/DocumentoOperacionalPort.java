package br.com.obra360.application.port.out;

import br.com.obra360.application.model.DocumentoProjeto;
import java.util.Optional;

public interface DocumentoOperacionalPort {
    Optional<DocumentoProjeto> buscar(long empresaId, long id);
    Arquivamento arquivar(long empresaId, long id, long autorId, String confirmacao);

    enum Arquivamento { CONCLUIDO, NAO_ENCONTRADO, TITULO_DIVERGENTE }
}
