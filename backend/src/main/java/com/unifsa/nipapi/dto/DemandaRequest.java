package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.unifsa.nipapi.dto.validacao.CampoCategorico;
import com.unifsa.nipapi.dto.validacao.ValorPermitido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

@Schema(description = "Dados para criar ou alterar uma demanda NIP. Os campos categóricos aceitam apenas os valores "
        + "de valores_validos.json, os mesmos usados no treino do modelo.")
public record DemandaRequest(
        @Schema(example = "Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual",
                description = "Assunto da demanda, com o caminho completo da classificação da ANS")
        @NotBlank(message = "O assunto é obrigatório")
        @ValorPermitido(CampoCategorico.ASSUNTO)
        String assunto,

        @Schema(example = "Assistencial", description = "Natureza da NIP",
                allowableValues = {"Assistencial", "Não Assistencial"})
        @NotBlank(message = "A natureza da NIP é obrigatória")
        @Pattern(regexp = "Assistencial|Não Assistencial",
                message = "A natureza da NIP deve ser 'Assistencial' ou 'Não Assistencial'")
        String naturezaNip,

        @Schema(example = "Coletivo Empresarial", description = "Tipo de plano do beneficiário")
        @NotBlank(message = "O tipo de plano é obrigatório")
        @ValorPermitido(CampoCategorico.TIPO_PLANO)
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

        @Schema(example = "Telefone", description = "Forma de contato do beneficiário com a ANS")
        @NotBlank(message = "A forma de contato com a ANS é obrigatória")
        @ValorPermitido(CampoCategorico.FORMA_CONTATO_ANS)
        String formaContatoAns,

        @Schema(example = "Medicina de Grupo", description = "Modalidade da operadora (opcional)")
        @ValorPermitido(CampoCategorico.MODALIDADE_OPERADORA)
        String modalidadeOperadora,

        @Schema(example = "POSTERIOR A 1999", description = "Época de adesão ao plano (opcional)")
        @ValorPermitido(CampoCategorico.EPOCA_ADESAO_PLANO)
        String epocaAdesaoPlano,

        @Schema(example = "Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)",
                description = "Tipos de coberturas contratadas (opcional)")
        @ValorPermitido(CampoCategorico.TIPOS_COBERTURAS_CONTRATADAS)
        String tiposCoberturasContratadas,

        @Schema(example = "PI", description = "UF do local de atendimento (opcional): uma das 27 siglas")
        @Pattern(
                regexp = "(?i)|AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO",
                message = "A UF do local de atendimento deve ser uma das 27 siglas de unidades federativas do Brasil"
        )
        String ufLocalAtendimento
) {
}
