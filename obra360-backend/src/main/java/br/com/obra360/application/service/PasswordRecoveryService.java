package br.com.obra360.application.service;

import br.com.obra360.application.port.out.PasswordRecoveryPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

public class PasswordRecoveryService {
    private final PasswordRecoveryPort port;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecoveryService(PasswordRecoveryPort port) {
        this.port = port;
    }

    public void request(String email) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        port.solicitar(email.trim(), token, hash(token));
    }

    public Optional<String> reset(String token, String password) {
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return Optional.of("A senha deve ter 12 caracteres e no máximo 72 bytes.");
        }
        if (!port.redefinir(hash(token), password)) {
            return Optional.of("Link inválido, utilizado ou expirado. Solicite uma nova recuperação.");
        }
        return Optional.empty();
    }

    public static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
