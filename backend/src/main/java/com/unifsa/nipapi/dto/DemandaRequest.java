package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Dados para criar ou alterar uma demanda NIP")
public record DemandaRequest(
        @Schema(example = "Cobertura assistencial", description = "Assunto da demanda")
        @NotBlank(message = "O assunto é obrigatório")
        @Size(max = 150, message = "O assunto deve ter no máximo 150 caracteres")
        String assunto,

        @Schema(example = "Assistencial", description = "Natureza da NIP",
                allowableValues = {"Assistencial", "Não Assistencial"})
        @NotBlank(message = "A natureza da NIP é obrigatória")
        @Pattern(regexp = "Assistencial|Não Assistencial",
                message = "A natureza da NIP deve ser 'Assistencial' ou 'Não Assistencial'")
        String naturezaNip,

        @Schema(example = "Coletivo empresarial", description = "Tipo de plano do beneficiário")
        @NotBlank(message = "O tipo de plano é obrigatório")
        @Size(max = 60, message = "O tipo de plano deve ter no máximo 60 caracteres")
        String tipoPlano,

        @Schema(example = "326305", description = "Registro ANS da operadora, com exatamente 6 dígitos")
        @NotBlank(message = "O registro da operadora é obrigatório")
        @Pattern(regexp = "\\d{6}", message = "O registro da operadora deve ter exatamente 6 dígitos numéricos")
        String registroOperadora,

        @Schema(example = "SP", description = "Sigla de uma das 27 unidades federativas")
        @NotBlank(message = "A UF é obrigatória")
        @Pattern(
                regexp = "(?i)AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO",
                message = "A UF deve ser uma das 27 siglas de unidades federativas do Brasil"
        )
        String uf,

        @Schema(example = "2026-11-20", description = "Data de abertura da demanda (não pode ser futura)")
        @NotNull(message = "A data de abertura é obrigatória")
        @PastOrPresent(message = "A data de abertura não pode ser futura")
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataAbertura,

        @Schema(example = "Central de atendimento telefônico", description = "Forma de contato do beneficiário com a ANS")
        @NotBlank(message = "A forma de contato com a ANS é obrigatória")
        @Size(max = 100, message = "A forma de contato com a ANS deve ter no máximo 100 caracteres")
        String formaContatoAns,

        @Schema(example = "Medicina de grupo", description = "Modalidade da operadora (opcional)")
        @Size(max = 100, message = "A modalidade da operadora deve ter no máximo 100 caracteres")
        String modalidadeOperadora,

        @Schema(example = "Posterior à Lei 9.656/98", description = "Época de adesão ao plano (opcional)")
        @Size(max = 100, message = "A época de adesão ao plano deve ter no máximo 100 caracteres")
        String epocaAdesaoPlano,

        @Schema(example = "Ambulatorial + Hospitalar com obstetrícia", description = "Tipos de coberturas contratadas (opcional)")
        @Size(max = 100, message = "Os tipos de coberturas contratadas devem ter no máximo 100 caracteres")
        String tiposCoberturasContratadas,

        @Schema(example = "PI", description = "UF do local de atendimento (opcional): uma das 27 siglas")
        @Pattern(
                regexp = "(?i)|AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO",
                message = "A UF do local de atendimento deve ser uma das 27 siglas de unidades federativas do Brasil"
        )
        String ufLocalAtendimento
) {
}
