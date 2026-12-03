package com.unifsa.nipapi.security;

import com.unifsa.nipapi.dto.validacao.CampoCategorico;
import com.unifsa.nipapi.service.ValoresValidosService;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Map;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "NIP API",
        version = "v1",
        description = "API do sistema de apoio à decisão para demandas NIP (ANS)"
))
@SecurityScheme(
        name = OpenApiConfig.ESQUEMA_BEARER,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {

    public static final String ESQUEMA_BEARER = "bearerAuth";

    private static final Map<String, CampoCategorico> CAMPOS_COM_LISTA = Map.of(
            "assunto", CampoCategorico.ASSUNTO,
            "formaContatoAns", CampoCategorico.FORMA_CONTATO_ANS,
            "modalidadeOperadora", CampoCategorico.MODALIDADE_OPERADORA,
            "tipoPlano", CampoCategorico.TIPO_PLANO,
            "epocaAdesaoPlano", CampoCategorico.EPOCA_ADESAO_PLANO,
            "tiposCoberturasContratadas", CampoCategorico.TIPOS_COBERTURAS_CONTRATADAS
    );

    @Bean
    @SuppressWarnings({"rawtypes", "unchecked"})
    public OpenApiCustomizer valoresAceitosNaDemanda(ValoresValidosService valoresValidosService) {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
                return;
            }
            Schema demanda = openApi.getComponents().getSchemas().get("DemandaRequest");
            if (demanda == null || demanda.getProperties() == null) {
                return;
            }
            CAMPOS_COM_LISTA.forEach((propriedade, campo) -> {
                Schema esquemaDoCampo = (Schema) demanda.getProperties().get(propriedade);
                if (esquemaDoCampo != null) {
                    esquemaDoCampo.setEnum(new ArrayList<>(valoresValidosService.valores(campo)));
                }
            });
        };
    }
}
