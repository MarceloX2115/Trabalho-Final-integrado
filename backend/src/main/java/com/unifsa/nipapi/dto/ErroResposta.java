package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErroResposta(
        OffsetDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String caminho,
        List<CampoInvalido> campos
) {

    public record CampoInvalido(String campo, String mensagem) {
    }

    public static ErroResposta de(HttpStatus status, String mensagem, String caminho) {
        return de(status, mensagem, caminho, List.of());
    }

    public static ErroResposta de(HttpStatus status, String mensagem, String caminho, List<CampoInvalido> campos) {
        return new ErroResposta(OffsetDateTime.now(), status.value(), status.getReasonPhrase(), mensagem, caminho, campos);
    }
}
