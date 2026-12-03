package com.unifsa.nipapi.dto;

import java.time.LocalDate;

public record FiltroAuditoriaPredicoes(
        LocalDate dataInicio,
        LocalDate dataFim,
        Long usuarioId,
        String faixa,
        Boolean comRevisao
) {
}
