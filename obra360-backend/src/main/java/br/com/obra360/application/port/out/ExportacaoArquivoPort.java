package br.com.obra360.application.port.out;

import java.io.IOException;
import java.nio.file.Path;

/** Recursos temporários privados para a geração e recuperação de exportações. */
public interface ExportacaoArquivoPort {
    AutoCloseable reserveExport() throws IOException;
    Path exportPath(String id) throws IOException;
}
