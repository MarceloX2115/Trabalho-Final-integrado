package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.FatorPredicao;
import com.unifsa.nipapi.dto.ModeloInfoResponse;
import com.unifsa.nipapi.dto.ModeloPredicaoRequest;
import com.unifsa.nipapi.dto.ModeloPredicaoResponse;
import com.unifsa.nipapi.exception.MetadadosModeloIndisponiveisException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@ConditionalOnProperty(name = "model.mock", havingValue = "true")
public class SimuladoModeloPredicaoClient implements ModeloPredicaoClient {

    private static final String PREFIXO_VERSAO = "simulado-";
    private static final String VERSAO_PADRAO = "0.1";
    private static final double LIMIAR_PADRAO = 0.45;
    private static final double CORTE_BAIXO_PADRAO = 0.35;
    private static final double CORTE_ALTO_PADRAO = 0.6;
    private static final Pattern NUMERO = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final List<String> ATRIBUTOS = List.of("assunto", "natureza_nip", "tipo_plano", "registro_operadora",
            "uf", "mes_abertura", "forma_contato_ans", "modalidade_operadora", "epoca_adesao_plano",
            "tipos_coberturas_contratadas", "uf_local_atendimento");

    private final ModeloInfoService modeloInfoService;

    public SimuladoModeloPredicaoClient(ModeloInfoService modeloInfoService) {
        this.modeloInfoService = modeloInfoService;
        log.warn("Modo simulado do modelo ATIVO (MODEL_MOCK=true): as predições são geradas aleatoriamente");
    }

    @Override
    public ModeloPredicaoResponse prever(ModeloPredicaoRequest entrada) {
        ParametrosDoModelo parametros = carregarParametros();
        ThreadLocalRandom aleatorio = ThreadLocalRandom.current();
        BigDecimal probabilidade = arredondar(aleatorio.nextDouble(0.05, 0.95));
        List<FatorPredicao> fatores = ATRIBUTOS.stream()
                .filter(atributo -> foiInformado(entrada, atributo))
                .map(atributo -> new FatorPredicao(atributo, arredondar(aleatorio.nextDouble(-0.3, 0.3))))
                .sorted(Comparator.comparing((FatorPredicao fator) -> fator.contribuicao().abs()).reversed())
                .limit(3)
                .toList();
        double valor = probabilidade.doubleValue();
        return new ModeloPredicaoResponse(
                probabilidade,
                valor >= parametros.limiar() ? 1 : 0,
                classificarFaixa(valor, parametros),
                fatores,
                PREFIXO_VERSAO + parametros.versao()
        );
    }

    private ParametrosDoModelo carregarParametros() {
        try {
            ModeloInfoResponse info = modeloInfoService.obter();
            Map<String, String> faixas = info.faixasRisco() == null ? Map.of() : info.faixasRisco();
            return new ParametrosDoModelo(
                    info.versao(),
                    info.limiarDecisao() == null ? LIMIAR_PADRAO : info.limiarDecisao().doubleValue(),
                    primeiroNumero(faixas.get("Baixo"), CORTE_BAIXO_PADRAO),
                    primeiroNumero(faixas.get("Alto"), CORTE_ALTO_PADRAO));
        } catch (MetadadosModeloIndisponiveisException ex) {
            return new ParametrosDoModelo(VERSAO_PADRAO, LIMIAR_PADRAO, CORTE_BAIXO_PADRAO, CORTE_ALTO_PADRAO);
        }
    }

    private double primeiroNumero(String texto, double padrao) {
        if (texto == null) {
            return padrao;
        }
        Matcher numero = NUMERO.matcher(texto);
        return numero.find() ? Double.parseDouble(numero.group()) : padrao;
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

    private String classificarFaixa(double probabilidade, ParametrosDoModelo parametros) {
        if (probabilidade < parametros.corteBaixo()) {
            return "BAIXO";
        }
        return probabilidade < parametros.corteAlto() ? "MEDIO" : "ALTO";
    }

    private BigDecimal arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(4, RoundingMode.HALF_UP);
    }

    private record ParametrosDoModelo(String versao, double limiar, double corteBaixo, double corteAlto) {
    }
}
