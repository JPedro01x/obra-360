package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.MedicaoFisicaException;
import br.com.obra360.application.model.MedicaoFisicaPage;
import br.com.obra360.application.port.out.GerenciarMedicoesFisicasPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

public final class GerenciarMedicoesFisicas {
    private static final long MAX_UPLOAD = 20L * 1024 * 1024;
    private final GerenciarMedicoesFisicasPort port;
    private final ListMedicoesFisicas list;
    public GerenciarMedicoesFisicas(GerenciarMedicoesFisicasPort port, ListMedicoesFisicas list) { this.port = port; this.list = list; }

    public MedicaoFisicaPage listar(long empresaId, long projetoId, int pagina) {
        try { return list.execute(empresaId, projetoId, pagina); }
        catch (IllegalArgumentException e) { throw invalid(e.getMessage()); }
        catch (ProjectNotFoundException e) { throw missing("Projeto não encontrado nesta empresa."); }
    }
    public java.util.List<GerenciarMedicoesFisicasPort.Evento> historico(long empresaId, long id) { return port.historico(empresaId, id); }
    public java.util.List<GerenciarMedicoesFisicasPort.Anexo> anexos(long empresaId, long id) { return port.anexos(empresaId, id); }
    public GerenciarMedicoesFisicasPort.Anexo anexar(long empresaId, long usuarioId, long id, String original,
            String contentType, byte[] content) {
        if (content == null || content.length == 0 || content.length > MAX_UPLOAD)
            throw invalid("Anexe um PDF, PNG ou JPEG de até 20 MB.");
        String mime = mime(content);
        if (contentType == null || !mime.equalsIgnoreCase(contentType)) throw invalid("O tipo informado não corresponde ao conteúdo do arquivo.");
        return port.anexar(empresaId, usuarioId, id, filename(original, mime), mime, content.clone(), hash(content));
    }
    public GerenciarMedicoesFisicasPort.Arquivo baixarAnexo(long empresaId, long id, long anexoId) {
        var file = port.baixarAnexo(empresaId, id, anexoId);
        if (!hash(file.conteudo()).equalsIgnoreCase(file.sha256())) throw conflict("Integridade do anexo divergente.");
        return file;
    }
    public GerenciarMedicoesFisicasPort.Medicao criar(long empresaId, long usuarioId, GerenciarMedicoesFisicasPort.NovaMedicao command) {
        return port.criar(empresaId, usuarioId, command);
    }
    public GerenciarMedicoesFisicasPort.Medicao atualizar(long empresaId, long usuarioId, long id, GerenciarMedicoesFisicasPort.EdicaoMedicao command) {
        return port.atualizar(empresaId, usuarioId, id, command);
    }
    public GerenciarMedicoesFisicasPort.Medicao aprovar(long empresaId, long usuarioId, long id) { return port.aprovar(empresaId, usuarioId, id); }
    public GerenciarMedicoesFisicasPort.Medicao liberar(long empresaId, long usuarioId, long id) { return port.liberar(empresaId, usuarioId, id); }

    private static String mime(byte[] bytes) {
        if (bytes.length >= 5 && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return "application/pdf";
        if (bytes.length >= 8 && Arrays.equals(Arrays.copyOf(bytes, 8), new byte[]{(byte)0x89,'P','N','G',0x0d,0x0a,0x1a,0x0a})) return "image/png";
        if (bytes.length >= 3 && (bytes[0]&255)==0xff && (bytes[1]&255)==0xd8 && (bytes[2]&255)==0xff) return "image/jpeg";
        throw invalid("Formato inválido. São aceitos PDF, PNG e JPEG.");
    }
    private static String filename(String original, String mime) {
        String extension = switch (mime) { case "application/pdf" -> ".pdf"; case "image/png" -> ".png"; default -> ".jpg"; };
        String safe = Optional.ofNullable(original).orElse("evidencia").replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]", "_").trim();
        if (safe.isBlank()) safe = "evidencia";
        int dot = safe.lastIndexOf('.');
        String supplied = dot >= 0 ? safe.substring(dot).toLowerCase(Locale.ROOT) : "";
        boolean matches = switch (mime) {
            case "application/pdf" -> supplied.isEmpty() || supplied.equals(".pdf");
            case "image/png" -> supplied.isEmpty() || supplied.equals(".png");
            default -> supplied.isEmpty() || supplied.equals(".jpg") || supplied.equals(".jpeg");
        };
        if (!matches) throw invalid("A extensão do arquivo não corresponde ao seu conteúdo.");
        if (supplied.isEmpty()) safe += extension;
        else if (!safe.endsWith(extension) && mime.equals("image/jpeg")) safe = safe.substring(0, dot) + extension;
        if (safe.length() > 255) { int prefix = 255 - extension.length(); if (Character.isHighSurrogate(safe.charAt(prefix - 1))) prefix--; safe = safe.substring(0, prefix) + extension; }
        return safe;
    }
    private static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
    private static MedicaoFisicaException invalid(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.INVALIDO, message); }
    private static MedicaoFisicaException conflict(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.CONFLITO, message); }
    private static MedicaoFisicaException missing(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.NAO_ENCONTRADO, message); }
}
