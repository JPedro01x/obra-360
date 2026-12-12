package br.com.obra360.application.port.out;

public interface PasswordRecoveryPort {
    void solicitar(String email, String token, String tokenHash);
    boolean redefinir(String tokenHash, String password);
}
