package br.com.obra360.infrastructure.integration.mail;

import br.com.obra360.application.exception.IntegracaoIndisponivelException;
import br.com.obra360.application.port.out.IntegrationSettingsPort;
import br.com.obra360.application.port.out.PasswordDeliveryPort;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

import java.util.Properties;

@Component
public class SmtpPasswordDeliveryAdapter implements PasswordDeliveryPort {
    private final IntegrationSettingsPort settings;

    public SmtpPasswordDeliveryAdapter(IntegrationSettingsPort settings) {
        this.settings = settings;
    }

    @Override
    public boolean available() {
        return settings.enabled("EMAIL_ENABLED") && settings.has("SMTP_HOST", "EMAIL_FROM", "APP_PUBLIC_URL");
    }

    @Override
    public void send(String recipient, String link) {
        if (!available()) throw new IntegracaoIndisponivelException("Recuperação por e-mail");
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(settings.get("SMTP_HOST"));
        boolean ssl = settings.enabled("SMTP_SSL");
        boolean local = java.util.Set.of("localhost", "127.0.0.1", "::1").contains(settings.get("SMTP_HOST"));
        boolean tls = !"false".equalsIgnoreCase(settings.get("SMTP_STARTTLS")) || (!local && !ssl);
        sender.setPort(Integer.parseInt(settings.get("SMTP_PORT", ssl ? "465" : "587")));
        sender.setUsername(settings.get("SMTP_USERNAME"));
        sender.setPassword(settings.secret("SMTP_PASSWORD"));
        sender.setDefaultEncoding("UTF-8");

        Properties properties = sender.getJavaMailProperties();
        properties.setProperty("mail.smtp.auth", String.valueOf(settings.has("SMTP_USERNAME")));
        properties.setProperty("mail.smtp.starttls.enable", String.valueOf(tls));
        properties.setProperty("mail.smtp.starttls.required", String.valueOf(tls));
        properties.setProperty("mail.smtp.ssl.enable", String.valueOf(ssl));
        properties.setProperty("mail.smtp.connectiontimeout", "5000");
        properties.setProperty("mail.smtp.timeout", "5000");
        properties.setProperty("mail.smtp.writetimeout", "5000");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.get("EMAIL_FROM"));
        message.setTo(recipient);
        message.setSubject("Obra360 — redefinição de senha");
        message.setText("Foi solicitada uma nova senha para sua conta Obra360. O link expira em 15 minutos e só pode ser utilizado uma vez.\n\n"
            + link + "\n\nSe você não fez a solicitação, ignore esta mensagem.\n\nPara consultar suas preferências ou sair das comunicações de marketing: "
            + settings.get("APP_PUBLIC_URL").replaceAll("/+$", "") + "/#privacidade");
        sender.send(message);
    }
}
