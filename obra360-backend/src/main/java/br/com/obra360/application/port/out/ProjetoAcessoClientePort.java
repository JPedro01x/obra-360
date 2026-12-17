package br.com.obra360.application.port.out;

public interface ProjetoAcessoClientePort {
    void atualizarUnidade(long empresaId, long projetoId, long acessoId, long unidadeId, long usuarioAutorId);
}
