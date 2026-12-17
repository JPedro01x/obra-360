package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PlantaPublicadaDetalhe;
import br.com.obra360.application.port.out.PlantasPublicadasClientePort;

public final class ConsultarPlantaPublicadaCliente {
    private final PlantasPublicadasClientePort plans;

    public ConsultarPlantaPublicadaCliente(PlantasPublicadasClientePort plans) {
        this.plans = plans;
    }

    public PlantaPublicadaDetalhe executar(long empresaId, long clienteId, long unidadeId, long modeloId) {
        if (empresaId < 1 || clienteId < 1 || unidadeId < 1 || modeloId < 1) {
            throw new IllegalArgumentException("Identificadores da consulta de planta inválidos.");
        }
        return plans.buscar(empresaId, clienteId, unidadeId, modeloId);
    }
}
