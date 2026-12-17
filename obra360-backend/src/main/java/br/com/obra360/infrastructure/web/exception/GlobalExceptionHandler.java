package br.com.obra360.infrastructure.web.exception;

import br.com.obra360.domain.exception.NfeInvalidaException;
import br.com.obra360.domain.exception.RecursoNaoEncontradoException;
import br.com.obra360.application.exception.ProjetoInvalidoException;
import br.com.obra360.application.exception.ConfirmacaoArquivamentoInvalidaException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.exception.AtendimentoConflitoException;
import br.com.obra360.application.exception.AtendimentoLimiteException;
import br.com.obra360.application.exception.AtendimentoNaoEncontradoException;
import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.ProjetoNaoEncontradoException;
import br.com.obra360.application.exception.CadastroNaoEncontradoException;
import br.com.obra360.application.exception.EmpresaWorkspaceNaoEncontradaException;
import br.com.obra360.application.exception.IntegracaoIndisponivelException;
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

    @ExceptionHandler(ProjetoInvalidoException.class)
    public ProblemDetail handleProjetoInvalido(ProjetoInvalidoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(EntradaInvalidaException.class)
    public ProblemDetail handleEntradaInvalida(EntradaInvalidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(AtendimentoNaoEncontradoException.class)
    public ProblemDetail handleAtendimentoNaoEncontrado(AtendimentoNaoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(AtendimentoConflitoException.class)
    public ProblemDetail handleAtendimentoConflito(AtendimentoConflitoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(AtendimentoLimiteException.class)
    public ProblemDetail handleAtendimentoLimite(AtendimentoLimiteException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ProblemDetail handleAcessoNegado(AcessoNegadoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(ProjetoNaoEncontradoException.class)
    public ProblemDetail handleProjetoNaoEncontrado(ProjetoNaoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CadastroNaoEncontradoException.class)
    public ProblemDetail handleCadastroNaoEncontrado(CadastroNaoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(EmpresaWorkspaceNaoEncontradaException.class)
    public ProblemDetail handleEmpresaWorkspaceNaoEncontrada(EmpresaWorkspaceNaoEncontradaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(IntegracaoIndisponivelException.class)
    public ProblemDetail handleIntegracaoIndisponivel(IntegracaoIndisponivelException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(ConfirmacaoArquivamentoInvalidaException.class)
    public ProblemDetail handleConfirmacaoArquivamentoInvalida(ConfirmacaoArquivamentoInvalidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({org.springframework.dao.DataIntegrityViolationException.class,
        org.hibernate.exception.ConstraintViolationException.class,jakarta.persistence.EntityExistsException.class})
    public ProblemDetail handleIntegrity(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "O registro já existe ou viola uma referência do cadastro.");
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
