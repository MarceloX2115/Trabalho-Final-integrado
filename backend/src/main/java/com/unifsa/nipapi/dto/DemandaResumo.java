package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.DemandaAnalise;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Dados principais da demanda analisada")
public record DemandaResumo(
        @Schema(example = "3") Long id,
        @Schema(example = "Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual") String assunto,
        @Schema(example = "Assistencial") String naturezaNip,
        @Schema(example = "Coletivo Empresarial") String tipoPlano,
        @Schema(example = "123456") String registroOperadora,
        @Schema(example = "PI") String uf,
        @Schema(example = "2026-08-15") LocalDate dataAbertura,
        @Schema(example = "Telefone") String formaContatoAns,
        @Schema(example = "Medicina de Grupo") String modalidadeOperadora,
        @Schema(example = "POSTERIOR A 1999") String epocaAdesaoPlano,
        @Schema(example = "Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)") String tiposCoberturasContratadas,
        @Schema(example = "PI") String ufLocalAtendimento,
        @Schema(example = "false", description = "true quando a demanda foi excluída (exclusão lógica)") boolean excluida,
        @Schema(example = "2026-12-03T11:00:00", description = "Vazio enquanto a demanda não foi excluída") LocalDateTime excluidaEm
) {

    public static DemandaResumo de(DemandaAnalise demanda) {
        return new DemandaResumo(demanda.getId(), demanda.getAssunto(), demanda.getNaturezaNip(), demanda.getTipoPlano(),
                demanda.getRegistroOperadora(), demanda.getUf(), demanda.getDataAbertura(), demanda.getFormaContatoAns(),
                demanda.getModalidadeOperadora(), demanda.getEpocaAdesaoPlano(), demanda.getTiposCoberturasContratadas(),
                demanda.getUfLocalAtendimento(), demanda.getExcluidaEm() != null, demanda.getExcluidaEm());
    }
}
