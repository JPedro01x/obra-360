package br.com.obra360.application.port.out;

public interface RegistrarAuditoriaOperacionalPort {
    void registrar(String acao, String recurso, Long recursoId, Long atorId);
}
