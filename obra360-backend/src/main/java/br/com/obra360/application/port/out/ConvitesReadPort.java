package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ConviteResumo;
import java.util.List;

public interface ConvitesReadPort {
    List<ConviteResumo> listar(long empresaId);
}
