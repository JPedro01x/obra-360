package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DecisaoPrivacidade;
import br.com.obra360.application.model.InformacaoPublicaPrivacidade;
import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.model.ResultadoAtualizacaoPrivacidade;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PrivacidadePort;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrivacidadeUseCasesTest {
    private final PrivacidadePort port = mock(PrivacidadePort.class);
    private final CurrentTenantPort tenant = mock(CurrentTenantPort.class);

    @Test void publicInfoCompoeDadosConfiguradosEVersaoVigente() {
        var useCase = new ConsultarInformacoesPrivacidade("dpo@obra360.test", "Obra360", "123", "Rua A");
        assertEquals(new InformacaoPublicaPrivacidade("2026-12-06", "dpo@obra360.test", "Obra360", "123", "Rua A"), useCase.executar());
    }

    @Test void preferenciasSemRegistroRetornamNaoAceito() {
        when(port.buscarPreferencias(7L, "2026-12-06")).thenReturn(Optional.empty());
        assertEquals(new PreferenciasPrivacidade("2026-12-06", false, false),
            new ConsultarPreferenciasPrivacidade(port).executar(7L));
    }

    @Test void preferenciasRetornamRegistroPersistido() {
        var saved = new PreferenciasPrivacidade("2026-12-06", true, true);
        when(port.buscarPreferencias(8L, "2026-12-06")).thenReturn(Optional.of(saved));
        assertEquals(saved, new ConsultarPreferenciasPrivacidade(port).executar(8L));
    }

    @Test void salvarValidaVersaoEConsentimentoDeMarketingAntesDaPersistencia() {
        var useCase = new SalvarPreferenciasPrivacidade(port, tenant);
        var stale = assertThrows(PrivacidadeException.class,
            () -> useCase.executar(7L, new DecisaoPrivacidade("antiga", true, false)));
        assertEquals(PrivacidadeException.Motivo.VERSAO_DESATUALIZADA, stale.motivo());
        var missingMarketing = assertThrows(PrivacidadeException.class,
            () -> useCase.executar(7L, new DecisaoPrivacidade("2026-12-06", true, null)));
        assertEquals(PrivacidadeException.Motivo.MARKETING_OBRIGATORIO, missingMarketing.motivo());
        verifyNoInteractions(port, tenant);
    }

    @Test void salvarUsaTenantAtualEDevolvePreferenciasPersistidas() {
        var accepted = new PreferenciasPrivacidade("2026-12-06", true, false);
        when(tenant.currentTenantId()).thenReturn(42L);
        when(port.salvarPreferencias(7L, 42L, "2026-12-06", true, false))
            .thenReturn(new ResultadoAtualizacaoPrivacidade.Salvo(accepted));
        assertEquals(accepted, new SalvarPreferenciasPrivacidade(port, tenant)
            .executar(7L, new DecisaoPrivacidade("2026-12-06", true, false)));
    }

    @Test void salvarConverteFalhasDeTenantEDePrimeiroAceite() {
        when(tenant.currentTenantId()).thenReturn(42L);
        var useCase = new SalvarPreferenciasPrivacidade(port, tenant);
        when(port.salvarPreferencias(7L, 42L, "2026-12-06", true, false))
            .thenReturn(new ResultadoAtualizacaoPrivacidade.UsuarioForaDaEmpresa());
        assertEquals(PrivacidadeException.Motivo.USUARIO_FORA_DA_EMPRESA,
            assertThrows(PrivacidadeException.class, () -> useCase.executar(7L,
                new DecisaoPrivacidade("2026-12-06", true, false))).motivo());
        when(port.salvarPreferencias(7L, 42L, "2026-12-06", false, false))
            .thenReturn(new ResultadoAtualizacaoPrivacidade.AceiteObrigatorio());
        assertEquals(PrivacidadeException.Motivo.ACEITE_OBRIGATORIO,
            assertThrows(PrivacidadeException.class, () -> useCase.executar(7L,
                new DecisaoPrivacidade("2026-12-06", false, false))).motivo());
    }
}
