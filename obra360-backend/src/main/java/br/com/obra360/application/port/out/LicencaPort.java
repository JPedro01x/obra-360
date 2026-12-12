package br.com.obra360.application.port.out;

public interface LicencaPort {
    enum Recurso { USUARIO, OBRA, MODELO }

    record Consumo(long usado, int limite) {}

    record Uso(String plano, long usuariosAtivos, long convitesPendentes, long projetos, long modelos,
        int limiteUsuarios, int limiteProjetos, int limiteModelos) {}

    Consumo bloquearEConsultar(Long empresaId, Recurso recurso);
    Uso consultar(Long empresaId);
}
