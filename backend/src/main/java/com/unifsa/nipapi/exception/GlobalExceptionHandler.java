package com.unifsa.nipapi.exception;

import com.unifsa.nipapi.dto.ErroResposta;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.temporal.Temporal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> tratarValidacao(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ErroResposta.CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new ErroResposta.CampoInvalido(erro.getField(), erro.getDefaultMessage()))
                .toList();
        return responder(HttpStatus.BAD_REQUEST, "Dados inválidos", request, campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResposta> tratarCorpoInvalido(HttpMessageNotReadableException ex, HttpServletRequest request) {
        if (ex.getCause() instanceof JacksonException causa && !causa.getPath().isEmpty()) {
            String campo = causa.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            if (!campo.isEmpty()) {
                return responder(HttpStatus.BAD_REQUEST, "Valor inválido ou em formato incorreto", request,
                        List.of(new ErroResposta.CampoInvalido(campo, descreverValorEsperado(causa))));
            }
        }
        return responder(HttpStatus.BAD_REQUEST, "Corpo da requisição ausente, mal formatado ou com valor não permitido", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResposta> tratarParametroInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        Class<?> tipoEsperado = ex.getRequiredType();
        String complemento = "";
        if (tipoEsperado != null && Temporal.class.isAssignableFrom(tipoEsperado)) {
            complemento = ". Use o formato AAAA-MM-DD";
        } else if (tipoEsperado != null && tipoEsperado.isEnum()) {
            complemento = ". Valores aceitos: " + Arrays.stream(tipoEsperado.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
        }
        return responder(HttpStatus.BAD_REQUEST, "Valor inválido para o parâmetro '" + ex.getName() + "'" + complemento, request);
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ErroResposta> tratarRequisicaoInvalida(RequisicaoInvalidaException ex, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResposta> tratarCredenciaisInvalidas(CredenciaisInvalidasException ex, HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResposta> tratarAcessoNegado(AccessDeniedException ex, HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, "Seu perfil não tem permissão para acessar este recurso", request);
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<ErroResposta> tratarAcessoNegadoAoRecurso(AcessoNegadoException ex, HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler({RecursoNaoEncontradoException.class, NoResourceFoundException.class})
    public ResponseEntity<ErroResposta> tratarNaoEncontrado(Exception ex, HttpServletRequest request) {
        String mensagem = ex instanceof RecursoNaoEncontradoException ? ex.getMessage() : "Recurso não encontrado";
        return responder(HttpStatus.NOT_FOUND, mensagem, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResposta> tratarMetodoNaoSuportado(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "Método " + ex.getMethod() + " não suportado nesta rota", request);
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ErroResposta> tratarConflito(ConflitoException ex, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResposta> tratarViolacaoIntegridade(DataIntegrityViolationException ex, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, "A operação conflita com dados já existentes", request);
    }

    @ExceptionHandler(ServicoModeloIndisponivelException.class)
    public ResponseEntity<ErroResposta> tratarModeloIndisponivel(ServicoModeloIndisponivelException ex, HttpServletRequest request) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), request);
    }

    @ExceptionHandler(MetadadosModeloIndisponiveisException.class)
    public ResponseEntity<ErroResposta> tratarMetadadosIndisponiveis(MetadadosModeloIndisponiveisException ex, HttpServletRequest request) {
        log.warn("Metadados do modelo indisponíveis: {}", ex.getMessage());
        return responder(HttpStatus.SERVICE_UNAVAILABLE, "Os metadados do modelo não estão disponíveis no momento", request);
    }

    @ExceptionHandler(RespostaModeloInvalidaException.class)
    public ResponseEntity<ErroResposta> tratarRespostaModeloInvalida(RespostaModeloInvalidaException ex, HttpServletRequest request) {
        log.warn("Resposta inválida do serviço do modelo: {}", ex.getMessage());
        return responder(HttpStatus.BAD_GATEWAY, ex.getMessage(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResposta> tratarErroInesperado(Exception ex, HttpServletRequest request) {
        log.error("Erro inesperado em {}", request.getRequestURI(), ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno ao processar a requisição", request);
    }

    private String descreverValorEsperado(JacksonException causa) {
        Class<?> tipoEsperado = causa instanceof MismatchedInputException entradaInvalida ? entradaInvalida.getTargetType() : null;
        if (tipoEsperado == null) {
            return "Valor em formato incorreto ou não permitido";
        }
        if (tipoEsperado.isEnum()) {
            String valoresAceitos = Arrays.stream(tipoEsperado.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            return "Valor não permitido. Valores aceitos: " + valoresAceitos;
        }
        if (Temporal.class.isAssignableFrom(tipoEsperado)) {
            return "Data em formato incorreto. Use o formato AAAA-MM-DD";
        }
        if (Number.class.isAssignableFrom(tipoEsperado) || tipoEsperado.isPrimitive()) {
            return "Valor deve ser numérico";
        }
        return "Valor em formato incorreto ou não permitido";
    }

    private ResponseEntity<ErroResposta> responder(HttpStatus status, String mensagem, HttpServletRequest request) {
        return responder(status, mensagem, request, List.of());
    }

    private ResponseEntity<ErroResposta> responder(HttpStatus status, String mensagem, HttpServletRequest request,
                                                   List<ErroResposta.CampoInvalido> campos) {
        return ResponseEntity.status(status).body(ErroResposta.de(status, mensagem, request.getRequestURI(), campos));
    }
}
