package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.RhDossiePort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GerenciarRhDossie {
    private static final Set<String> CATEGORIAS = Set.of("ADMISSAO", "CONTRATO", "ADITIVO", "COMPROVANTE", "CERTIFICADO", "DESLIGAMENTO", "OUTRO");
    private static final int MAX_BYTES = 20 * 1024 * 1024;
    private final RhDossiePort port;

    public GerenciarRhDossie(RhDossiePort port) { this.port = port; }

    public RhDossiePort.Page<RhDossiePort.Document> documentos(long empresaId, Long usuarioId, Long funcionarioId, int page, int size, boolean incluirArquivados) {
        validarPagina(page, size);
        return port.documentos(empresaId, usuarioId, funcionarioId, page, size, incluirArquivados);
    }

    public RhDossiePort.Document enviar(long empresaId, long usuarioId, long funcionarioId, String titulo,
            String categoria, Long documentoAnteriorId, java.time.LocalDate dataValidade,
            String nomeOriginal, byte[] conteudo) {
        String nome = Optional.ofNullable(nomeOriginal).orElse("documento").replaceAll("[\\p{Cntrl}\\\\/]", "_").trim();
        if (titulo == null || titulo.isBlank() || titulo.trim().length() > 150 || !CATEGORIAS.contains(categoria)
                || conteudo == null || conteudo.length == 0 || conteudo.length > MAX_BYTES)
            throw new IllegalArgumentException("Confira título, categoria e arquivo (máximo de 20 MB).");
        if (nome.isEmpty() || nome.length() > 255) throw new IllegalArgumentException("Nome de arquivo inválido.");
        String mime = detectarMime(conteudo, nome);
        return port.enviar(empresaId, usuarioId, new RhDossiePort.Upload(funcionarioId, titulo.trim(), categoria,
                documentoAnteriorId, dataValidade, nome, mime, conteudo.clone(), sha256(conteudo)));
    }

    public RhDossiePort.Download baixar(long empresaId, long usuarioId, long documentoId) {
        return port.baixar(empresaId, usuarioId, documentoId);
    }

    public RhDossiePort.Document arquivar(long empresaId, long usuarioId, long documentoId, boolean arquivado, long versao) {
        if (versao < 0) throw new IllegalArgumentException("Versão inválida.");
        return port.arquivar(empresaId, usuarioId, documentoId, arquivado, versao);
    }

    public RhDossiePort.Page<java.util.Map<String, Object>> historico(long empresaId, Long usuarioId, Long funcionarioId, int page, int size) {
        validarPagina(page, size);
        return port.historico(empresaId, usuarioId, funcionarioId, page, size);
    }

    private static void validarPagina(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 100) throw new IllegalArgumentException("Página inválida.");
    }

    private static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new IllegalStateException("Não foi possível validar o arquivo.", e); }
    }

    private static String detectarMime(byte[] bytes, String filename) {
        String name = filename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf") && bytes.length >= 5 && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return "application/pdf";
        if (name.endsWith(".png") && bytes.length >= 8 && Arrays.equals(Arrays.copyOf(bytes, 8), new byte[]{(byte)137,80,78,71,13,10,26,10})) return "image/png";
        if ((name.endsWith(".jpg") || name.endsWith(".jpeg")) && bytes.length >= 3 && (bytes[0]&255)==255 && (bytes[1]&255)==216 && (bytes[2]&255)==255) return "image/jpeg";
        throw new IllegalArgumentException("Envie PDF, PNG ou JPEG com conteúdo compatível com a extensão.");
    }
}
