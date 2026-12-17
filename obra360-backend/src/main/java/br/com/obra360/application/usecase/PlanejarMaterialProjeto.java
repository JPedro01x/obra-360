package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;

public final class PlanejarMaterialProjeto {
    private final ProjetoMateriaisPlanejadosPort plannedMaterials;

    public PlanejarMaterialProjeto(ProjetoMateriaisPlanejadosPort plannedMaterials) {
        this.plannedMaterials = plannedMaterials;
    }

    public void executar(long empresaId, long projetoId, long usuarioAutorId, MaterialPlanejadoNovo material) {
        plannedMaterials.adicionar(empresaId, projetoId, usuarioAutorId, material);
    }
}
