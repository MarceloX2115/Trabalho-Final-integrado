package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.FatorPredicao;
import com.unifsa.nipapi.dto.ModeloPredicaoRequest;
import com.unifsa.nipapi.dto.ModeloPredicaoResponse;
import com.unifsa.nipapi.dto.PredicaoResponse;
import com.unifsa.nipapi.entity.DemandaAnalise;
import com.unifsa.nipapi.entity.EntidadeAuditada;
import com.unifsa.nipapi.entity.TipoOperacao;
import com.unifsa.nipapi.entity.Perfil;
import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.entity.ResultadoPredicao;
import com.unifsa.nipapi.entity.Usuario;
import com.unifsa.nipapi.exception.AcessoNegadoException;
import com.unifsa.nipapi.exception.ConflitoException;
import com.unifsa.nipapi.exception.RecursoNaoEncontradoException;
import com.unifsa.nipapi.exception.RespostaModeloInvalidaException;
import com.unifsa.nipapi.repository.PredicaoRepository;
import com.unifsa.nipapi.repository.UsuarioRepository;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PredicaoService {

    private static final TypeReference<List<FatorPredicao>> TIPO_LISTA_FATORES = new TypeReference<>() {
    };
    private static final List<String> FAIXAS_VALIDAS = List.of("BAIXO", "MEDIO", "ALTO");
    private static final int TAMANHO_MAXIMO_VERSAO = 40;

    private final DemandaService demandaService;
    private final PredicaoRepository predicaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ModeloPredicaoClient modeloPredicaoClient;
    private final JsonMapper jsonMapper;
    private final RegistroOperacaoService registroOperacaoService;

    public PredicaoResponse prever(Long demandaId, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado.perfil() != Perfil.OPERADOR) {
            throw new AcessoNegadoException("Somente usuários com perfil OPERADOR podem gerar predições");
        }
        DemandaAnalise demanda = demandaService.carregarComPermissaoDeAlteracao(demandaId, usuarioAutenticado);
        if (demanda.getFormaContatoAns() == null || demanda.getFormaContatoAns().isBlank()) {
            throw new ConflitoException("A demanda " + demandaId + " não tem a forma de contato com a ANS preenchida. "
                    + "Atualize a demanda antes de gerar a predição.");
        }
        Usuario solicitante = usuarioRepository.findById(usuarioAutenticado.id())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário do token não encontrado"));
        ModeloPredicaoResponse resultadoModelo = modeloPredicaoClient.prever(ModeloPredicaoRequest.de(demanda));
        ResultadoPredicao resultado = converterResultado(resultadoModelo.resultado());
        validar(resultadoModelo);
        List<FatorPredicao> fatores = resultadoModelo.fatores() == null ? List.of() : resultadoModelo.fatores();

        Predicao predicao = new Predicao();
        predicao.setDemanda(demanda);
        predicao.setUsuario(solicitante);
        predicao.setResultado(resultado);
        predicao.setProbabilidade(resultadoModelo.probabilidade().setScale(4, RoundingMode.HALF_UP));
        predicao.setFaixaRisco(resultadoModelo.faixa());
        predicao.setPrincipaisFatores(jsonMapper.writeValueAsString(fatores));
        predicao.setVersaoModelo(resultadoModelo.versaoModelo());
        Predicao salva = predicaoRepository.save(predicao);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.PREDIZER, EntidadeAuditada.PREDICAO, salva.getId());
        return PredicaoResponse.de(salva, fatores);
    }

    @Transactional(readOnly = true)
    public List<PredicaoResponse> listarPorDemanda(Long demandaId, UsuarioAutenticado usuarioAutenticado) {
        demandaService.carregarComPermissaoDeLeitura(demandaId, usuarioAutenticado);
        return converter(predicaoRepository.findAllByDemandaIdOrderByDataHoraDesc(demandaId));
    }

    @Transactional(readOnly = true)
    public List<PredicaoResponse> listarPorUsuario(Long usuarioId, UsuarioAutenticado usuarioAutenticado) {
        if (!usuarioAutenticado.isGestor() && !usuarioAutenticado.id().equals(usuarioId)) {
            throw new AcessoNegadoException("Você só pode consultar as próprias predições");
        }
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new RecursoNaoEncontradoException("Usuário " + usuarioId + " não encontrado");
        }
        return converter(predicaoRepository.findAllByUsuarioIdOrderByDataHoraDesc(usuarioId));
    }

    private List<PredicaoResponse> converter(List<Predicao> predicoes) {
        return predicoes.stream()
                .map(predicao -> PredicaoResponse.de(predicao, lerFatores(predicao.getPrincipaisFatores())))
                .toList();
    }

    List<FatorPredicao> lerFatores(String fatoresEmJson) {
        if (fatoresEmJson == null || fatoresEmJson.isBlank()) {
            return List.of();
        }
        return jsonMapper.readValue(fatoresEmJson, TIPO_LISTA_FATORES);
    }

    private ResultadoPredicao converterResultado(Integer codigoResultado) {
        return ResultadoPredicao.doCodigoModelo(codigoResultado)
                .orElseThrow(() -> new RespostaModeloInvalidaException(
                        "O serviço do modelo retornou o resultado '" + codigoResultado + "', mas só são aceitos 0 ou 1"));
    }

    private void validar(ModeloPredicaoResponse resposta) {
        BigDecimal probabilidade = resposta.probabilidade();
        if (probabilidade == null || probabilidade.compareTo(BigDecimal.ZERO) < 0 || probabilidade.compareTo(BigDecimal.ONE) > 0) {
            throw new RespostaModeloInvalidaException("O serviço do modelo retornou uma probabilidade fora do intervalo de 0 a 1");
        }
        if (!FAIXAS_VALIDAS.contains(resposta.faixa())) {
            throw new RespostaModeloInvalidaException("O serviço do modelo retornou a faixa '" + resposta.faixa()
                    + "', mas só são aceitas " + String.join(", ", FAIXAS_VALIDAS));
        }
        exigirTexto(resposta.versaoModelo(), "versao_modelo", TAMANHO_MAXIMO_VERSAO);
    }

    private void exigirTexto(String valor, String campo, int tamanhoMaximo) {
        if (valor == null || valor.isBlank() || valor.length() > tamanhoMaximo) {
            throw new RespostaModeloInvalidaException(
                    "O serviço do modelo retornou o campo '" + campo + "' vazio ou com mais de " + tamanhoMaximo + " caracteres");
        }
    }
}
