package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.port.out.EmpresasPort;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmpresasUseCasesTest {
    private final EmpresasPort port = mock(EmpresasPort.class);

    @Test void listaEmpresasDevolveRegistrosDoPort() {
        var rows = List.of(new EmpresaRegistro(2L,"12345678000199","Obras SA","Obras","OPERACAO",OffsetDateTime.parse("2026-12-11T12:00Z")));
        when(port.listar()).thenReturn(rows);
        assertEquals(rows, new ListarEmpresas(port).executar());
    }

    @Test void buscaMantemOptionalParaControllerTraduzir404() {
        var row = new EmpresaRegistro(3L,"12345678000190","Construtora","Construtora","OPERACAO",null);
        when(port.buscar(3L)).thenReturn(Optional.of(row));
        when(port.buscar(4L)).thenReturn(Optional.empty());
        assertEquals(Optional.of(row), new BuscarEmpresa(port).executar(3L));
        assertTrue(new BuscarEmpresa(port).executar(4L).isEmpty());
    }

    @Test void cadastrarDelegaRegistroSemDetalhesDePersistencia() {
        var input = new EmpresaRegistro(null,"12345678000191","Empresa Nova","Nova","OPERACAO",null);
        var saved = new EmpresaRegistro(5L,input.cnpj(),input.razaoSocial(),input.nomeFantasia(),input.ambienteDados(),OffsetDateTime.now());
        when(port.salvar(input)).thenReturn(saved);
        assertEquals(saved, new CadastrarEmpresa(port).executar(input));
        verify(port).salvar(input);
    }
}
