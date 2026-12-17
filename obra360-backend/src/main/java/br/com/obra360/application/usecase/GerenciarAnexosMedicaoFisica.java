package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MedicaoFisicaAnexoConteudo;
import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.port.out.MedicaoFisicaAnexoPort;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

public class GerenciarAnexosMedicaoFisica {
    private static final long LIMITE_BYTES = 20L * 1024 * 1024;
    private final MedicaoFisicaAnexoPort anexos;

    public GerenciarAnexosMedicaoFisica(MedicaoFisicaAnexoPort anexos) {
        this.anexos = anexos;
    }

    public MedicaoFisicaAnexoResumo anexar(long empresaId, long usuarioId, long medicaoId, String nome,
                                           String mimeInformado, byte[] conteudo) {
        validarIdentidade(empresaId, usuarioId, medicaoId);
        if (conteudo == null || conteudo.length == 0 || conteudo.length > LIMITE_BYTES)
            throw new IllegalArgumentException("Anexe um PDF, PNG ou JPEG de até 20 MB.");
        String mime = detectarMime(conteudo);
        if (mimeInformado == null || !mime.equalsIgnoreCase(mimeInformado))
            throw new IllegalArgumentException("O tipo informado não corresponde ao conteúdo do arquivo.");
        String nomeSeguro = normalizarNome(nome, mime);
        return anexos.anexar(empresaId, usuarioId, medicaoId, nomeSeguro, mime, conteudo.clone(), sha256(conteudo));
    }

    public Optional<MedicaoFisicaAnexoConteudo> baixar(long empresaId, long medicaoId, long anexoId) {
        if (empresaId < 1 || medicaoId < 1 || anexoId < 1)
            throw new IllegalArgumentException("Empresa, medição e anexo devem ser válidos.");
        return anexos.baixar(empresaId, medicaoId, anexoId);
    }

    private void validarIdentidade(long empresaId, long usuarioId, long medicaoId) {
        if (empresaId < 1 || usuarioId < 1 || medicaoId < 1)
            throw new IllegalArgumentException("Empresa, usuário e medição devem ser válidos.");
    }

    private String detectarMime(byte[] bytes) {
        if (bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-') return "application/pdf";
        if (bytes.length >= 8 && (bytes[0] & 255) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
            && (bytes[4] & 255) == 0x0d && (bytes[5] & 255) == 0x0a && (bytes[6] & 255) == 0x1a && (bytes[7] & 255) == 0x0a) return "image/png";
        if (bytes.length >= 3 && (bytes[0] & 255) == 0xff && (bytes[1] & 255) == 0xd8 && (bytes[2] & 255) == 0xff) return "image/jpeg";
        throw new IllegalArgumentException("Formato inválido. São aceitos PDF, PNG e JPEG.");
    }

    private String normalizarNome(String filename, String mime) {
        String extension = switch (mime) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> throw new IllegalArgumentException("Formato não permitido.");
        };
        String safe = Optional.ofNullable(filename).orElse("evidencia")
            .replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]", "_").trim();
        if (safe.isBlank()) safe = "evidencia";
        int dot = safe.lastIndexOf('.');
        String supplied = dot >= 0 ? safe.substring(dot).toLowerCase(java.util.Locale.ROOT) : "";
        boolean matches = switch (mime) {
            case "application/pdf" -> supplied.isEmpty() || supplied.equals(".pdf");
            case "image/png" -> supplied.isEmpty() || supplied.equals(".png");
            case "image/jpeg" -> supplied.isEmpty() || supplied.equals(".jpg") || supplied.equals(".jpeg");
            default -> false;
        };
        if (!matches) throw new IllegalArgumentException("A extensão do arquivo não corresponde ao seu conteúdo.");
        if (supplied.isEmpty()) safe += extension;
        else if (!safe.endsWith(extension) && mime.equals("image/jpeg")) safe = safe.substring(0, dot) + extension;
        if (safe.length() > 255) {
            int prefix = Math.max(1, 255 - extension.length());
            if (Character.isHighSurrogate(safe.charAt(prefix - 1))) prefix--;
            safe = safe.substring(0, prefix) + extension;
        }
        return safe;
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }
}
