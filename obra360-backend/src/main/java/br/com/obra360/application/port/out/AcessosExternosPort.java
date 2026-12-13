package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public interface AcessosExternosPort {
    record Acesso(Long id, Long empresaId, Long usuarioId, String perfil, Long projetoObraId,
                  Long unidadeImobiliariaId, Long fornecedorB2bId) {}
    enum Falha { PERFIL_INTERNO, UNIDADE_OBRIGATORIA, FORNECEDOR_OBRIGATORIO, UNIDADE_INVALIDA, FORNECEDOR_INVALIDO }
    record ResultadoConcessao(Acesso acesso, Falha falha) {}
    enum ResultadoReserva { RESERVADA, NAO_ENCONTRADA, INDISPONIVEL }
    record Cotacao(Long id, Long empresaId, Long fornecedorB2bId, Long requisicaoCompraId,
                   String codigoCotacao, BigDecimal valorProposta, Integer prazoEntregaDias,
                   String statusCotacao, OffsetDateTime dataCriacao) {}
    record Chamado(Long id, Long unidadeImobiliariaId, Long usuarioClienteId, String codigoChamado,
                   String descricaoDefeito, String categoriaDefeito, String statusChamado,
                   OffsetDateTime dataAbertura, OffsetDateTime dataAtendimento, Long coberturaId,
                   String situacaoCobertura, String motivoAvaliacao, Long avaliadorId,
                   OffsetDateTime vistoriaEm, Long responsavelVistoriaId, Long ordemServicoId) {}
    enum FalhaProposta { ACESSO_INVALIDO, REQUISICAO_INVALIDA, ITEM_INVALIDO, DUPLICADA }
    record ResultadoProposta(Cotacao cotacao, FalhaProposta falha) {}
    record AcessoListagem(Long id, Long usuarioId, String usuarioNome, String perfil, Long projetoObraId,
                          String projetoNome, Long unidadeImobiliariaId, String unidadeCodigo,
                          Long fornecedorB2bId, String fornecedorNome) {}
    record PaginaAcessos(List<AcessoListagem> items, long total, int page, int size) {}

    PaginaAcessos listar(Long empresaId, int page, int size);
    ResultadoConcessao conceder(Long empresaId, Long usuarioId, Long projetoObraId,
                                 Long unidadeId, Long fornecedorId, Long autorId);
    boolean revogar(Long empresaId, Long acessoId, Long autorId);
    ResultadoReserva reservar(Long empresaId, Long usuarioId, Long unidadeId);
    ResultadoProposta propor(Long empresaId, Long usuarioId, Long acessoId, Long requisicaoId,
                             BigDecimal valor, int prazoDias, String codigo, Long autorId);
    Chamado abrirChamado(Long empresaId, Long clienteId, Long unidadeId, String descricao, String categoria);
}
