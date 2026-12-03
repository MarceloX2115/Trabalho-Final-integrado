package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.unifsa.nipapi.entity.DemandaAnalise;

public record ModeloPredicaoRequest(
        @JsonProperty("assunto") String assunto,
        @JsonProperty("natureza_nip") String naturezaNip,
        @JsonProperty("tipo_plano") String tipoPlano,
        @JsonProperty("registro_operadora") String registroOperadora,
        @JsonProperty("uf") String uf,
        @JsonProperty("mes_abertura") int mesAbertura,
        @JsonProperty("forma_contato_ans") String formaContatoAns,
        @JsonProperty("modalidade_operadora") String modalidadeOperadora,
        @JsonProperty("epoca_adesao_plano") String epocaAdesaoPlano,
        @JsonProperty("tipos_coberturas_contratadas") String tiposCoberturasContratadas,
        @JsonProperty("uf_local_atendimento") String ufLocalAtendimento
) {

    public static ModeloPredicaoRequest de(DemandaAnalise demanda) {
        return new ModeloPredicaoRequest(
                demanda.getAssunto(),
                demanda.getNaturezaNip(),
                demanda.getTipoPlano(),
                demanda.getRegistroOperadora(),
                demanda.getUf(),
                demanda.getDataAbertura().getMonthValue(),
                demanda.getFormaContatoAns(),
                demanda.getModalidadeOperadora(),
                demanda.getEpocaAdesaoPlano(),
                demanda.getTiposCoberturasContratadas(),
                demanda.getUfLocalAtendimento()
        );
    }
}
