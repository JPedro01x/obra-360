package br.com.obra360.application.port.out;

public interface PasswordDeliveryPort {
    boolean available();
    void send(String recipient, String link);
}
