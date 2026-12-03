package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.ModeloInfoResponse;
import com.unifsa.nipapi.exception.MetadadosModeloIndisponiveisException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ModeloInfoService {

    private final Path caminhoMetadados;
    private final JsonMapper jsonMapper;

    public ModeloInfoService(@Value("${model.metadata-path}") String caminhoMetadados, JsonMapper jsonMapper) {
        this.caminhoMetadados = Path.of(caminhoMetadados).toAbsolutePath().normalize();
        this.jsonMapper = jsonMapper;
    }

    public ModeloInfoResponse obter() {
        try {
            String conteudo = Files.readString(caminhoMetadados, StandardCharsets.UTF_8);
            ModeloInfoResponse metadados = jsonMapper.readValue(conteudo, ModeloInfoResponse.class);
            if (metadados == null || metadados.versao() == null || metadados.versao().isBlank()) {
                throw new MetadadosModeloIndisponiveisException("Arquivo " + caminhoMetadados + " sem o campo 'versao'", null);
            }
            return metadados;
        } catch (IOException | JacksonException ex) {
            throw new MetadadosModeloIndisponiveisException("Falha ao ler " + caminhoMetadados + ": " + ex.getMessage(), ex);
        }
    }
}
