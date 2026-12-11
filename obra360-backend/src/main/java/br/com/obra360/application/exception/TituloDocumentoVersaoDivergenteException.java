package br.com.obra360.application.exception;

public class TituloDocumentoVersaoDivergenteException extends IllegalArgumentException {
    public TituloDocumentoVersaoDivergenteException() {
        super("Use o mesmo título para uma nova versão.");
    }
}
