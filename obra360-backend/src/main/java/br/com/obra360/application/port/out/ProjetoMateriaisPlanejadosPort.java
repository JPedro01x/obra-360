package br.com.obra360.application.port.out;

import br.com.obra360.application.model.MaterialPlanejadoNovo;

public interface ProjetoMateriaisPlanejadosPort {
    void adicionar(long empresaId, long projetoId, long usuarioAutorId, MaterialPlanejadoNovo material);
    void atualizar(long empresaId, long projetoId, long materialId, long usuarioAutorId,
                   MaterialPlanejadoNovo material);
}
