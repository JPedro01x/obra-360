package br.com.obra360.application.port.out;

public interface VerificarIdentidadeGooglePort {
    record Identidade(String subject, String email) {}

    boolean available();

    Identidade verify(String credential, String nonce);
}
