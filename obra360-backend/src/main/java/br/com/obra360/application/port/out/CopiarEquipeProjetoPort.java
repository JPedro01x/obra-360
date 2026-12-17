package br.com.obra360.application.port.out;

public interface CopiarEquipeProjetoPort {
    void copiar(long empresaId, long projetoDestinoId, long equipeOrigemId, long usuarioAutorId);
}
