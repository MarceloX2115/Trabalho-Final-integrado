package com.unifsa.nipapi.entity;

import java.util.Arrays;
import java.util.Optional;

public enum ResultadoPredicao {
    RESOLVIDA(0, "Tendência de a reclamação ser resolvida na mediação"),
    NAO_RESOLVIDA(1, "Risco de a reclamação não ser resolvida na mediação");

    private final int codigoModelo;
    private final String descricao;

    ResultadoPredicao(int codigoModelo, String descricao) {
        this.codigoModelo = codigoModelo;
        this.descricao = descricao;
    }

    public int getCodigoModelo() {
        return codigoModelo;
    }

    public String getDescricao() {
        return descricao;
    }

    public static Optional<ResultadoPredicao> doCodigoModelo(Integer codigo) {
        return Arrays.stream(values())
                .filter(resultado -> codigo != null && resultado.codigoModelo == codigo)
                .findFirst();
    }
}
