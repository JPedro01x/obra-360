package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PlantaPublicadaDetalhe;
import br.com.obra360.application.model.PlantaPublicadaResumo;

import java.util.List;

public interface PlantasPublicadasClientePort {
    List<PlantaPublicadaResumo> listar(long empresaId, long clienteId, long unidadeId);
    PlantaPublicadaDetalhe buscar(long empresaId, long clienteId, long unidadeId, long modeloId);
}
