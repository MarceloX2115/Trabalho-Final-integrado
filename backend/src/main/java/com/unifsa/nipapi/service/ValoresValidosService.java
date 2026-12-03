package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.validacao.CampoCategorico;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ValoresValidosService {

    static final String ARQUIVO = "valores_validos.json";

    private final Map<CampoCategorico, List<String>> valoresPorCampo = new EnumMap<>(CampoCategorico.class);
    private final Map<CampoCategorico, Set<String>> conjuntoPorCampo = new EnumMap<>(CampoCategorico.class);

    public ValoresValidosService(JsonMapper jsonMapper) {
        Map<String, List<String>> conteudo = ler(jsonMapper);
        for (CampoCategorico campo : CampoCategorico.values()) {
            List<String> valores = conteudo.get(campo.getChaveNoArquivo());
            if (valores == null || valores.isEmpty()) {
                throw new IllegalStateException("O arquivo " + ARQUIVO + " não tem a lista " + campo.getChaveNoArquivo());
            }
            valoresPorCampo.put(campo, List.copyOf(valores));
            conjuntoPorCampo.put(campo, new LinkedHashSet<>(valores));
        }
    }

    public boolean aceita(CampoCategorico campo, String valor) {
        return valor != null && conjuntoPorCampo.get(campo).contains(valor.trim());
    }

    public List<String> valores(CampoCategorico campo) {
        return valoresPorCampo.get(campo);
    }

    private static Map<String, List<String>> ler(JsonMapper jsonMapper) {
        try (InputStream entrada = new ClassPathResource(ARQUIVO).getInputStream()) {
            return jsonMapper.readValue(entrada, new TypeReference<>() {
            });
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível ler " + ARQUIVO + " do classpath", ex);
        }
    }
}
