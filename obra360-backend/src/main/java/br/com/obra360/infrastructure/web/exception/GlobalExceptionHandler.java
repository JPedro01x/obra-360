package br.com.obra360.infrastructure.web.exception;

import br.com.obra360.application.service.AcessoFuncionarioService;
import br.com.obra360.application.service.ComprasService;
import br.com.obra360.application.service.RhHistoricoService;

import br.com.obra360.application.service.NfeReceiptService;

import br.com.obra360.application.exception.AtendimentoException;
import br.com.obra360.application.exception.NotificacoesException;
import br.com.obra360.application.exception.PortalColaboradorException;
import br.com.obra360.application.exception.SessoesAcessoException;
import br.com.obra360.application.exception.DiagnosticoQualidadeException;
import br.com.obra360.application.exception.PrivacidadeException;
import br.com.obra360.application.exception.PreparacaoTrabalhistaException;
import br.com.obra360.application.exception.ExportacaoEmpresaException;
import br.com.obra360.application.exception.ConvitesException;
import br.com.obra360.application.exception.ContaException;
import br.com.obra360.application.exception.GestaoComplementarException;
import br.com.obra360.application.exception.AcessosExternosException;
import br.com.obra360.application.exception.ArquivadosException;
import br.com.obra360.application.exception.MedicaoFisicaException;
import br.com.obra360.application.exception.ConfiguracaoProjetoException;
import br.com.obra360.application.exception.RecursosHumanosConsultaException;
import br.com.obra360.application.exception.ModelosObraConsultaException;
import br.com.obra360.application.exception.WorkspaceOptionsException;
import br.com.obra360.application.usecase.GerenciarCronograma;
import br.com.obra360.application.usecase.ConsultarSefaz;

import br.com.obra360.application.service.LicencaService.LimiteAtingido;

import br.com.obra360.domain.exception.NfeInvalidaException;
import br.com.obra360.domain.exception.PeriodoPlanejadoInvalidoException;
import br.com.obra360.domain.exception.RecursoNaoEncontradoException;
import jakarta.persistence.OptimisticLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;

/**
 * Handler Global de Exceções da API REST do Obra360.
 * Retorna respostas padronizadas segundo o RFC 7807 (Problem Details for HTTP APIs),
 * tratando também erros de concorrência (Race Conditions) e segurança.
 */
@RestControllerAdvice
@lombok.extern.slf4j.Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(WorkspaceOptionsException.class)
    public ProblemDetail handleWorkspaceOptions(WorkspaceOptionsException ex) {
        var status = ex.codigo() == WorkspaceOptionsException.Codigo.NAO_ENCONTRADO
                ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ModelosObraConsultaException.class)
    public ProblemDetail handleConsultaModelosObra(ModelosObraConsultaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RecursosHumanosConsultaException.class)
    public ProblemDetail handleConsultaRecursosHumanos(RecursosHumanosConsultaException ex) {
        var status = ex.codigo() == RecursosHumanosConsultaException.Codigo.NAO_ENCONTRADO
                ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ConfiguracaoProjetoException.class)
    public ProblemDetail handleConfiguracaoProjeto(ConfiguracaoProjetoException ex) {
        var status = switch (ex.codigo()) {
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case INVALIDO -> HttpStatus.BAD_REQUEST;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(MedicaoFisicaException.class)
    public ProblemDetail handleMedicaoFisica(MedicaoFisicaException ex) {
        var status = switch (ex.codigo()) {
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case INDISPONIVEL -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ArquivadosException.class)
    public ProblemDetail handleArquivados(ArquivadosException ex) {
        var status = switch (ex.codigo()) {
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case INVALIDO -> HttpStatus.BAD_REQUEST;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(AcessosExternosException.class)
    public ProblemDetail handleAcessosExternos(AcessosExternosException ex) {
        var status = switch (ex.codigo()) {
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case PROIBIDO -> HttpStatus.FORBIDDEN;
            case INVALIDO -> HttpStatus.BAD_REQUEST;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(GestaoComplementarException.class)
    public ProblemDetail handleGestaoComplementar(GestaoComplementarException ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ContaException.class)
    public ProblemDetail handleConta(ContaException ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ConvitesException.class)
    public ProblemDetail handleConvites(ConvitesException ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ConsultarSefaz.Falha.class)
    public ProblemDetail handleSefaz(ConsultarSefaz.Falha ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case PROIBIDO -> HttpStatus.FORBIDDEN;
            case INDISPONIVEL -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(AtendimentoException.class)
    public ProblemDetail handleAtendimento(AtendimentoException ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(NotificacoesException.class)
    public ProblemDetail handleNotifications(NotificacoesException ex) {
        var status = ex.codigo() == NotificacoesException.Codigo.INVALIDA
                ? HttpStatus.BAD_REQUEST : HttpStatus.NOT_FOUND;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(PortalColaboradorException.class)
    public ProblemDetail handlePortalColaborador(PortalColaboradorException ex) {
        var status = ex.codigo() == PortalColaboradorException.Codigo.INVALIDO
                ? HttpStatus.BAD_REQUEST : HttpStatus.NOT_FOUND;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(SessoesAcessoException.class)
    public ProblemDetail handleSessoesAcesso(SessoesAcessoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DiagnosticoQualidadeException.class)
    public ProblemDetail handleDiagnosticoQualidade(DiagnosticoQualidadeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(PrivacidadeException.class)
    public ProblemDetail handlePrivacidade(PrivacidadeException ex) {
        var status = ex.codigo() == PrivacidadeException.Codigo.PROIBIDO
                ? HttpStatus.FORBIDDEN : HttpStatus.BAD_REQUEST;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(PreparacaoTrabalhistaException.class)
    public ProblemDetail handlePreparacaoTrabalhista(PreparacaoTrabalhistaException ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADA -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case LIMITE_EXCEDIDO -> HttpStatus.PAYLOAD_TOO_LARGE;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ExportacaoEmpresaException.class)
    public ProblemDetail handleExportacaoEmpresa(ExportacaoEmpresaException ex) {
        var status = ex.codigo() == ExportacaoEmpresaException.Codigo.IP_BLOQUEADO
                ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.BAD_REQUEST;
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(ComprasService.Falha.class)
    public ProblemDetail handlePurchase(ComprasService.Falha ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case PROIBIDO -> HttpStatus.FORBIDDEN;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(RhHistoricoService.MotivoObrigatorio.class)
    public ProblemDetail handleMissingReason(RhHistoricoService.MotivoObrigatorio ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(AcessoFuncionarioService.Falha.class)
    public ProblemDetail handleEmployeeAccess(AcessoFuncionarioService.Falha ex) {
        var status = switch (ex.codigo()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case PROIBIDO -> HttpStatus.FORBIDDEN;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    }

    @ExceptionHandler(NfeReceiptService.NotaInvalida.class)
    public ProblemDetail handleInvalidInvoice(NfeReceiptService.NotaInvalida ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(NfeReceiptService.SaldoExcedido.class)
    public ProblemDetail handleInvoiceStockLimit(NfeReceiptService.SaldoExcedido ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(GerenciarCronograma.Conflito.class)
    public ProblemDetail handleScheduleConflict(GerenciarCronograma.Conflito ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(LimiteAtingido.class)
    public ProblemDetail handleLicenseLimit(LimiteAtingido ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ProblemDetail handleFileLimit(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE,"O arquivo excede o limite de 20 MB.");
    }
    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
        org.springframework.http.converter.HttpMessageNotReadableException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public ProblemDetail handleValidation(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Confira os campos obrigatórios e seus formatos.");
    }

    @ExceptionHandler({org.springframework.dao.DataIntegrityViolationException.class,
        org.hibernate.exception.ConstraintViolationException.class,jakarta.persistence.EntityExistsException.class})
    public ProblemDetail handleIntegrity(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "O registro já existe ou viola uma referência do cadastro.");
    }

    @ExceptionHandler(PeriodoPlanejadoInvalidoException.class)
    public ProblemDetail handleInvalidPlanningPeriod(PeriodoPlanejadoInvalidoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ProblemDetail handleStatus(org.springframework.web.server.ResponseStatusException ex) {
        return ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getReason() == null ? "Operação indisponível." : ex.getReason());
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ProblemDetail handleAccess(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Acesso não autorizado.");
    }

    @ExceptionHandler({OptimisticLockException.class, ObjectOptimisticLockingFailureException.class})
    public ProblemDetail handleRaceConditionException(Exception ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Conflito de concorrência detectado: O registro foi modificado por outra operação simultânea. Por favor, tente novamente."
        );
        problemDetail.setTitle("Conflito de Concorrência (Race Condition Prevented)");
        problemDetail.setType(URI.create("https://obra360.com.br/erros/concorrencia-race-condition"));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("codigo_erro", "RACE_CONDITION_OPTIMISTIC_LOCK");
        return problemDetail;
    }

    @ExceptionHandler(NfeInvalidaException.class)
    public ProblemDetail handleNfeInvalidaException(NfeInvalidaException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );
        problemDetail.setTitle("Erro de Conciliação Fiscal NFe");
        problemDetail.setType(URI.create("https://obra360.com.br/erros/nfe-invalida"));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("codigo_erro", "FISCAL_NFE_DV_INVALIDO");
        return problemDetail;
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail handleRecursoNaoEncontradoException(RecursoNaoEncontradoException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );
        problemDetail.setTitle("Recurso Não Encontrado");
        problemDetail.setType(URI.create("https://obra360.com.br/erros/recurso-nao-encontrado"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ProblemDetail handleMissingResource(Exception ex) {return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,"Recurso não encontrado.");}

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotSupported(org.springframework.web.HttpRequestMethodNotSupportedException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.METHOD_NOT_ALLOWED,
                "O método HTTP informado não é permitido para este recurso."
        );
        problemDetail.setTitle("Método não permitido");
        HttpHeaders headers = new HttpHeaders();
        if (ex.getSupportedHttpMethods() != null) {
            headers.setAllow(ex.getSupportedHttpMethods());
        }
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).headers(headers).body(problemDetail);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        log.error("Falha interna requestId={}",org.slf4j.MDC.get("requestId"),ex);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno inesperado no servidor."
        );
        problemDetail.setTitle("Erro Interno do Servidor");
        problemDetail.setType(URI.create("https://obra360.com.br/erros/erro-interno"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }
}
