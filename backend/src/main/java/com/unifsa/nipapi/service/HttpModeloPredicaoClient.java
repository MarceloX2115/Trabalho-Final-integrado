package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.ModeloPredicaoRequest;
import com.unifsa.nipapi.dto.ModeloPredicaoResponse;
import com.unifsa.nipapi.exception.RespostaModeloInvalidaException;
import com.unifsa.nipapi.exception.ServicoModeloIndisponivelException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;

@Slf4j
@Component
@ConditionalOnProperty(name = "model.mock", havingValue = "false", matchIfMissing = true)
public class HttpModeloPredicaoClient implements ModeloPredicaoClient {

    private static final String MENSAGEM_INDISPONIVEL =
            "O serviço do modelo de predição está indisponível no momento. Tente novamente mais tarde.";

    private final RestClient restClient;

    public HttpModeloPredicaoClient(@Value("${model.service-url}") String urlServico,
                                    @Value("${model.connect-timeout}") Duration tempoLimiteConexao,
                                    @Value("${model.read-timeout}") Duration tempoLimiteLeitura) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(tempoLimiteConexao).build();
        JdkClientHttpRequestFactory fabricaRequisicoes = new JdkClientHttpRequestFactory(httpClient);
        fabricaRequisicoes.setReadTimeout(tempoLimiteLeitura);
        this.restClient = RestClient.builder()
                .baseUrl(urlServico)
                .requestFactory(new BufferingClientHttpRequestFactory(fabricaRequisicoes))
                .build();
    }

    @Override
    public ModeloPredicaoResponse prever(ModeloPredicaoRequest entrada) {
        try {
            ModeloPredicaoResponse resposta = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(entrada)
                    .retrieve()
                    .body(ModeloPredicaoResponse.class);
            if (resposta == null) {
                throw new RespostaModeloInvalidaException("O serviço do modelo retornou uma resposta vazia");
            }
            return resposta;
        } catch (ResourceAccessException | HttpServerErrorException ex) {
            log.warn("Falha ao chamar o serviço do modelo: {}", ex.getMessage());
            throw new ServicoModeloIndisponivelException(MENSAGEM_INDISPONIVEL, ex);
        } catch (RestClientException ex) {
            log.warn("Resposta inesperada do serviço do modelo: {}", ex.getMessage());
            throw new RespostaModeloInvalidaException("O serviço do modelo retornou uma resposta inválida", ex);
        }
    }
}
