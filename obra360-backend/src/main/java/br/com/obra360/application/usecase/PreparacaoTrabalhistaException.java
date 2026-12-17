package br.com.obra360.application.usecase;

public final class PreparacaoTrabalhistaException extends RuntimeException {
    public enum Motivo { FOLHA_NAO_ENCONTRADA, FOLHA_NAO_FECHADA, LIMITE_EXCEDIDO }
    private final Motivo motivo;
    public PreparacaoTrabalhistaException(Motivo motivo) { super(motivo.name()); this.motivo = motivo; }
    public Motivo motivo() { return motivo; }
}
