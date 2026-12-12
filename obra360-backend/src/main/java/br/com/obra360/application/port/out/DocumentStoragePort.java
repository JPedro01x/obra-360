package br.com.obra360.application.port.out;

import java.io.IOException;
import java.nio.file.Path;

public interface DocumentStoragePort {
    String put(byte[] bytes) throws IOException;
    byte[] read(String reference) throws IOException;
    void delete(String reference) throws IOException;
    String putRh(byte[] bytes) throws IOException;
    byte[] readRh(String reference) throws IOException;
    void deleteRh(String reference) throws IOException;
    AutoCloseable reserveExport() throws IOException;
    Path exportPath(String id) throws IOException;
}
