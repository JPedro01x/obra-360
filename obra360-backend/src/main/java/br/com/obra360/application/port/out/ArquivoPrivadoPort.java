package br.com.obra360.application.port.out;

import java.io.IOException;

/** Operações de arquivo privado usadas pelos casos de uso, sem expor detalhes do provedor. */
public interface ArquivoPrivadoPort {
    String put(byte[] bytes) throws IOException;
    byte[] read(String reference) throws IOException;
    void delete(String reference) throws IOException;
    String putRh(byte[] bytes) throws IOException;
    byte[] readRh(String reference) throws IOException;
    void deleteRh(String reference) throws IOException;
}
