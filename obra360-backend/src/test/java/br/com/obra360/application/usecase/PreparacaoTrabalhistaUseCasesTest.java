package br.com.obra360.application.usecase;

import br.com.obra360.application.model.LancamentoExportacaoFolha;
import br.com.obra360.application.model.ResultadoExportacaoFolha;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PreparacaoTrabalhistaUseCasesTest {
    private final PreparacaoTrabalhistaPort port = mock(PreparacaoTrabalhistaPort.class);
    private final CurrentTenantPort tenant = mock(CurrentTenantPort.class);

    @Test void statusExplicitaQueCalculosLegaisEEnvioEsocialNaoEstaoAtivos() {
        when(tenant.currentTenantId()).thenReturn(31L);
        when(port.contarFuncionariosAtivos(31L)).thenReturn(17L);
        var status = new ConsultarPreparacaoTrabalhista(port, tenant).executar();
        assertFalse(status.calculosLegaisAtivos());
        assertFalse(status.envioEsocialAtivo());
        assertEquals(17L, status.funcionariosAtivos());
        assertEquals(4, status.preRequisitos().size());
    }

    @Test void exportaCsvUtf8ComBOMAspasEProtecaoDeFormula() {
        when(tenant.currentTenantId()).thenReturn(31L);
        when(port.carregarExportacao(31L, 8L, 12L)).thenReturn(new ResultadoExportacaoFolha.Valida(8L,
            List.of(new LancamentoExportacaoFolha("001", "Funcionária", "2026-12", "=CMD()", "Lançamento; seguro", "PROVENTO", new BigDecimal("10.50")))));
        var arquivo = new ExportarFolhaParaContabilidade(port, tenant).executar(8L, 12L);
        String csv = new String(arquivo.conteudo(), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFFmatricula;nome;competencia;codigo;descricao;natureza;valor\r\n"));
        assertTrue(csv.contains("\"'=CMD()\""));
        assertTrue(csv.contains("\"Lançamento; seguro\""));
        assertEquals("folha-contabilidade-8.csv", arquivo.nomeArquivo());
    }

    @Test void exportaMapeiaFolhaAusenteStatusAbertoELimite() {
        when(tenant.currentTenantId()).thenReturn(31L);
        var useCase = new ExportarFolhaParaContabilidade(port, tenant);
        when(port.carregarExportacao(31L, 8L, 12L)).thenReturn(new ResultadoExportacaoFolha.FolhaNaoEncontrada());
        assertEquals(PreparacaoTrabalhistaException.Motivo.FOLHA_NAO_ENCONTRADA,
            assertThrows(PreparacaoTrabalhistaException.class, () -> useCase.executar(8L, 12L)).motivo());
        when(port.carregarExportacao(31L, 9L, 12L)).thenReturn(new ResultadoExportacaoFolha.FolhaNaoFechada());
        assertEquals(PreparacaoTrabalhistaException.Motivo.FOLHA_NAO_FECHADA,
            assertThrows(PreparacaoTrabalhistaException.class, () -> useCase.executar(9L, 12L)).motivo());
        when(port.carregarExportacao(31L, 10L, 12L)).thenReturn(new ResultadoExportacaoFolha.LimiteExcedido());
        assertEquals(PreparacaoTrabalhistaException.Motivo.LIMITE_EXCEDIDO,
            assertThrows(PreparacaoTrabalhistaException.class, () -> useCase.executar(10L, 12L)).motivo());
    }
}
