package br.com.obra360.application.usecase;

public final class PrivacidadeException extends RuntimeException {
    public enum Motivo { VERSAO_DESATUALIZADA, MARKETING_OBRIGATORIO, USUARIO_FORA_DA_EMPRESA, ACEITE_OBRIGATORIO }
    private final Motivo motivo;

    public PrivacidadeException(Motivo motivo) { super(motivo.name()); this.motivo = motivo; }
    public Motivo motivo() { return motivo; }
}
