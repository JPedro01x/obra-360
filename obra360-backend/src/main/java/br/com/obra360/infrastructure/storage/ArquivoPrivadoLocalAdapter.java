package br.com.obra360.infrastructure.storage;

import br.com.obra360.application.port.out.ArquivoPrivadoPort;
import br.com.obra360.application.port.out.ExportacaoArquivoPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Implementação local dos arquivos privados e temporários de exportação. */
@Component
public class ArquivoPrivadoLocalAdapter implements ArquivoPrivadoPort, ExportacaoArquivoPort {
    private final Path root;
    private final long maxBytes;
    private final TenantStorageQuota tenantQuota;
    private long reservedBytes;

    @Autowired
    public ArquivoPrivadoLocalAdapter(
        @Value("${obra360.storage.directory:./data/documentos}") String directory,
        @Value("${DOCUMENT_STORAGE_MAX_BYTES:10737418240}") long maxBytes,
        ObjectProvider<TenantStorageQuota> tenantQuota
    ) {
        this(directory, maxBytes, tenantQuota.getIfAvailable());
    }

    public ArquivoPrivadoLocalAdapter(String directory) {
        this(directory, 10L * 1024 * 1024 * 1024, (TenantStorageQuota) null);
    }

    public ArquivoPrivadoLocalAdapter(String directory, long maxBytes) {
        this(directory, maxBytes, (TenantStorageQuota) null);
    }

    public ArquivoPrivadoLocalAdapter(String directory, long maxBytes, TenantStorageQuota tenantQuota) {
        if (maxBytes < 1) throw new IllegalArgumentException("DOCUMENT_STORAGE_MAX_BYTES deve ser positivo.");
        this.root = Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        this.tenantQuota = tenantQuota;
    }

    @Override public synchronized String put(byte[] bytes) throws IOException {
        String key = UUID.randomUUID().toString();
        Files.createDirectories(root);
        checkQuota(bytes.length);
        writeAccounted(root.resolve(key), key, bytes);
        return key;
    }

    @Override public synchronized String putRh(byte[] bytes) throws IOException {
        String key = UUID.randomUUID().toString();
        Path directory = root.resolve("rh");
        Files.createDirectories(directory);
        checkQuota(bytes.length);
        writeAccounted(directory.resolve(key), "rh:" + key, bytes);
        return "rh:" + key;
    }

    private Long tenant() { return br.com.obra360.infrastructure.security.TenantContext.getCurrentTenant(); }

    private void writeAccounted(Path file, String reference, byte[] bytes) throws IOException {
        if (tenantQuota != null) tenantQuota.reserve(reference, tenant(), bytes.length);
        try { write(file, bytes); }
        catch (IOException | RuntimeException ex) {
            if (tenantQuota != null && Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) tenantQuota.release(reference);
            throw ex;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) return;
                    synchronized (ArquivoPrivadoLocalAdapter.this) {
                        try {
                            Files.deleteIfExists(file);
                            if (tenantQuota != null) tenantQuota.release(reference);
                        } catch (IOException | RuntimeException ex) {
                            org.slf4j.LoggerFactory.getLogger(ArquivoPrivadoLocalAdapter.class)
                                .warn("Storage rollback cleanup incomplete; reconcile retained reservation.");
                        }
                    }
                }
            });
        }
    }

    private void authorize(String reference) {
        if (tenantQuota != null) tenantQuota.authorize(reference, tenant());
    }

    private synchronized void remove(Path file, String reference) throws IOException {
        authorize(reference);
        if (TransactionSynchronizationManager.isSynchronizationActive()
            && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    try { removeNow(file, reference); }
                    catch (IOException | RuntimeException ex) {
                        org.slf4j.LoggerFactory.getLogger(ArquivoPrivadoLocalAdapter.class)
                            .warn("Storage deletion cleanup incomplete; reconcile retained reservation.");
                    }
                }
            });
        } else removeNow(file, reference);
    }

    private synchronized void removeNow(Path file, String reference) throws IOException {
        Files.deleteIfExists(file);
        if (tenantQuota != null) tenantQuota.release(reference);
    }

    private void write(Path file, byte[] bytes) throws IOException {
        try { Files.write(file, bytes, StandardOpenOption.CREATE_NEW); }
        catch (FileAlreadyExistsException ex) { throw ex; }
        catch (IOException ex) {
            try { Files.deleteIfExists(file); }
            catch (IOException cleanup) { ex.addSuppressed(cleanup); }
            throw ex;
        }
    }

    private void checkQuota(int incoming) throws IOException {
        if (maxBytes < 1) throw new IllegalStateException("DOCUMENT_STORAGE_MAX_BYTES deve ser positivo.");
        long used = 0;
        try (var files = Files.walk(root)) {
            var iterator = files.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).iterator();
            while (iterator.hasNext()) {
                used = Math.addExact(used, Files.size(iterator.next()));
                if (used > maxBytes) break;
            }
        }
        if (incoming > maxBytes - used - reservedBytes) {
            throw new ResponseStatusException(HttpStatus.INSUFFICIENT_STORAGE,
                "Limite de armazenamento local atingido. Contate o administrador do servidor.");
        }
    }

    @Override public synchronized AutoCloseable reserveExport() throws IOException {
        Files.createDirectories(root);
        checkQuota(300 * 1024 * 1024);
        reservedBytes += 300L * 1024 * 1024;
        var closed = new AtomicBoolean();
        return () -> {
            synchronized (this) {
                if (closed.compareAndSet(false, true)) reservedBytes -= 300L * 1024 * 1024;
            }
        };
    }

    @Override public Path exportPath(String id) throws IOException {
        if (!UUID.fromString(id).toString().equals(id)) throw new IllegalArgumentException("Identificador inválido.");
        Path directory = root.resolve("exportacoes");
        Files.createDirectories(directory);
        return directory.resolve(id + ".zip");
    }

    private String key(String reference, boolean hr) throws IOException {
        if (reference != null && (reference.startsWith("s3:") || reference.startsWith("s3rh:")))
            throw new NoSuchFileException("Arquivo externo não disponível no armazenamento local.");
        String pattern = hr ? "rh:[0-9a-fA-F-]{36}" : "[0-9a-fA-F-]{36}";
        if (reference == null || !reference.matches(pattern)) throw new IllegalArgumentException("Referência de arquivo inválida.");
        String value = hr ? reference.substring(3) : reference;
        try {
            if (!UUID.fromString(value).toString().equalsIgnoreCase(value)) throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Referência de arquivo inválida.");
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    @Override public byte[] read(String reference) throws IOException {
        String id = key(reference, false);
        authorize(id);
        return Files.readAllBytes(root.resolve(id));
    }

    @Override public void delete(String reference) throws IOException {
        String id = key(reference, false);
        remove(root.resolve(id), id);
    }

    @Override public byte[] readRh(String reference) throws IOException {
        String id = key(reference, true);
        authorize("rh:" + id);
        return Files.readAllBytes(root.resolve("rh").resolve(id));
    }

    @Override public void deleteRh(String reference) throws IOException {
        String id = key(reference, true);
        remove(root.resolve("rh").resolve(id), "rh:" + id);
    }
}
