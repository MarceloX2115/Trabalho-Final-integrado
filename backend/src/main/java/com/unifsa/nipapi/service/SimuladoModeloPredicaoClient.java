package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.FatorPredicao;
import com.unifsa.nipapi.dto.ModeloPredicaoRequest;
import com.unifsa.nipapi.dto.ModeloPredicaoResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Component
@ConditionalOnProperty(name = "model.mock", havingValue = "true")
public class SimuladoModeloPredicaoClient implements ModeloPredicaoClient {

    private static final String VERSAO_SIMULADA = "simulado-0.1";
    private static final List<String> ATRIBUTOS = List.of("assunto", "natureza_nip", "tipo_plano", "registro_operadora",
            "uf", "mes_abertura", "forma_contato_ans", "modalidade_operadora", "epoca_adesao_plano",
            "tipos_coberturas_contratadas", "uf_local_atendimento");

    public SimuladoModeloPredicaoClient() {
        log.warn("Modo simulado do modelo ATIVO (MODEL_MOCK=true): as predições são geradas aleatoriamente");
    }

    @Override
    public ModeloPredicaoResponse prever(ModeloPredicaoRequest entrada) {
        ThreadLocalRandom aleatorio = ThreadLocalRandom.current();
        BigDecimal probabilidade = arredondar(aleatorio.nextDouble(0.05, 0.95));
        List<FatorPredicao> fatores = ATRIBUTOS.stream()
                .filter(atributo -> foiInformado(entrada, atributo))
                .map(atributo -> new FatorPredicao(atributo, arredondar(aleatorio.nextDouble(-0.3, 0.3))))
                .sorted(Comparator.comparing((FatorPredicao fator) -> fator.contribuicao().abs()).reversed())
                .limit(3)
                .toList();
        return new ModeloPredicaoResponse(
                probabilidade,
                probabilidade.doubleValue() >= 0.5 ? 1 : 0,
                classificarFaixa(probabilidade.doubleValue()),
                fatores,
                VERSAO_SIMULADA
        );
    }

    private boolean foiInformado(ModeloPredicaoRequest entrada, String atributo) {
        String valor = switch (atributo) {
            case "modalidade_operadora" -> entrada.modalidadeOperadora();
            case "epoca_adesao_plano" -> entrada.epocaAdesaoPlano();
            case "tipos_coberturas_contratadas" -> entrada.tiposCoberturasContratadas();
            case "uf_local_atendimento" -> entrada.ufLocalAtendimento();
            case "forma_contato_ans" -> entrada.formaContatoAns();
            default -> atributo;
        };
        return valor != null && !valor.isBlank();
    }

    private String classificarFaixa(double probabilidade) {
        if (probabilidade < 0.4) {
            return "BAIXO";
        }
        return probabilidade < 0.7 ? "MEDIO" : "ALTO";
    }

    private BigDecimal arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(4, RoundingMode.HALF_UP);
    }
}
