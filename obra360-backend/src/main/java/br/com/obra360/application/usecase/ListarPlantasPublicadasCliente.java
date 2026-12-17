package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PlantaPublicadaResumo;
import br.com.obra360.application.port.out.PlantasPublicadasClientePort;

import java.util.List;

public final class ListarPlantasPublicadasCliente {
    private final PlantasPublicadasClientePort plans;

    public ListarPlantasPublicadasCliente(PlantasPublicadasClientePort plans) {
        this.plans = plans;
    }

    public List<PlantaPublicadaResumo> executar(long empresaId, long clienteId, long unidadeId) {
        validar(empresaId, clienteId, unidadeId);
        return plans.listar(empresaId, clienteId, unidadeId);
    }

    private static void validar(long empresaId, long clienteId, long unidadeId) {
        if (empresaId < 1 || clienteId < 1 || unidadeId < 1) {
            throw new IllegalArgumentException("Identificadores da consulta de planta inválidos.");
        }
    }
}
