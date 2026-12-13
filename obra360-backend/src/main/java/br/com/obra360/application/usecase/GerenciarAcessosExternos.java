package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessosExternosException;
import br.com.obra360.application.port.out.AcessosExternosPort;
import java.math.BigDecimal;
import java.util.UUID;

public class GerenciarAcessosExternos {
    private final AcessosExternosPort port;
    public GerenciarAcessosExternos(AcessosExternosPort port) { this.port = port; }

    public AcessosExternosPort.PaginaAcessos listar(Long empresaId, int page, int size) {
        if (empresaId == null || empresaId < 1 || page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw new AcessosExternosException(AcessosExternosException.Codigo.INVALIDO, "Página inválida.");
        }
        return port.listar(empresaId, page, size);
    }

    public AcessosExternosPort.Acesso conceder(Long empresaId, Long usuarioId, Long projetoObraId,
                                                Long unidadeId, Long fornecedorId, Long autorId) {
        var result = port.conceder(empresaId, usuarioId, projetoObraId, unidadeId, fornecedorId, autorId);
        if (result.falha() != null) {
            String message = switch (result.falha()) {
                case PERFIL_INTERNO -> "Selecione um usuário com perfil externo.";
                case UNIDADE_OBRIGATORIA -> "Vincule a unidade do cliente.";
                case FORNECEDOR_OBRIGATORIO -> "Vincule o fornecedor da conta.";
                case UNIDADE_INVALIDA -> "Unidade deve pertencer à obra selecionada.";
                case FORNECEDOR_INVALIDO -> "Fornecedor não encontrado nesta empresa.";
            };
            throw new AcessosExternosException(AcessosExternosException.Codigo.INVALIDO, message);
        }
        return result.acesso();
    }

    public void revogar(Long empresaId, Long acessoId, Long autorId) {
        if (!port.revogar(empresaId, acessoId, autorId))
            throw new AcessosExternosException(AcessosExternosException.Codigo.NAO_ENCONTRADO,
                    "Registro não vinculado à sua conta.");
    }

    public void reservar(Long empresaId, Long usuarioId, Long unidadeId) {
        var result = port.reservar(empresaId, usuarioId, unidadeId);
        if (result == AcessosExternosPort.ResultadoReserva.NAO_ENCONTRADA)
            throw new AcessosExternosException(AcessosExternosException.Codigo.NAO_ENCONTRADO,
                    "Registro não vinculado à sua conta.");
        if (result == AcessosExternosPort.ResultadoReserva.INDISPONIVEL)
            throw new AcessosExternosException(AcessosExternosException.Codigo.CONFLITO,
                    "Unidade não está mais disponível.");
    }

    public AcessosExternosPort.Cotacao enviarProposta(Long empresaId, Long usuarioId, Long acessoId,
                                                       Long requisicaoId, BigDecimal valor, int prazoDias,
                                                       Long autorId) {
        String codigo = "PRO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        var result = port.propor(empresaId, usuarioId, acessoId, requisicaoId, valor, prazoDias, codigo, autorId);
        if (result.falha() != null) {
            boolean conflict = result.falha() == AcessosExternosPort.FalhaProposta.DUPLICADA;
            String message = switch (result.falha()) {
                case ACESSO_INVALIDO -> "Registro não vinculado à sua conta.";
                case REQUISICAO_INVALIDA -> "Requisição não encontrada ou não está aceitando propostas.";
                case ITEM_INVALIDO -> "Material não pertence à obra vinculada.";
                case DUPLICADA -> "Já existe uma proposta deste fornecedor para esta requisição.";
            };
            throw new AcessosExternosException(conflict ? AcessosExternosException.Codigo.CONFLITO
                    : AcessosExternosException.Codigo.NAO_ENCONTRADO, message);
        }
        return result.cotacao();
    }

    public AcessosExternosPort.Chamado abrirChamado(Long empresaId, Long clienteId, Long unidadeId,
                                                     String descricao, String categoria) {
        var chamado = port.abrirChamado(empresaId, clienteId, unidadeId, descricao, categoria);
        if (chamado == null)
            throw new AcessosExternosException(AcessosExternosException.Codigo.NAO_ENCONTRADO,
                    "Registro não vinculado à sua conta.");
        return chamado;
    }
}
