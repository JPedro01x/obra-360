package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;

public final class AtualizarMaterialPlanejadoProjeto {
    private final ProjetoMateriaisPlanejadosPort plannedMaterials;

    public AtualizarMaterialPlanejadoProjeto(ProjetoMateriaisPlanejadosPort plannedMaterials) {
        this.plannedMaterials = plannedMaterials;
    }

    public void executar(long empresaId, long projetoId, long materialId, long usuarioAutorId,
                         MaterialPlanejadoNovo material) {
        plannedMaterials.atualizar(empresaId, projetoId, materialId, usuarioAutorId, material);
    }
}
