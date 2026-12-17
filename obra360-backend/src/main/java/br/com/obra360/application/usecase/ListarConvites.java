package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ConviteResumo;
import br.com.obra360.application.port.out.ConvitesReadPort;
import java.util.List;
import java.util.Objects;

public final class ListarConvites {
    private final ConvitesReadPort convites;
    public ListarConvites(ConvitesReadPort convites) { this.convites = Objects.requireNonNull(convites); }

    public List<ConviteResumo> executar(Long empresaId) {
        if (empresaId == null || empresaId <= 0) throw new IllegalArgumentException("Empresa inválida.");
        return convites.listar(empresaId);
    }
}
