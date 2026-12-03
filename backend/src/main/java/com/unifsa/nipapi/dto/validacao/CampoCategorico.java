package com.unifsa.nipapi.dto.validacao;

public enum CampoCategorico {
    ASSUNTO("ASSUNTO", "O assunto"),
    FORMA_CONTATO_ANS("FORMA_CONTATO_ANS", "A forma de contato com a ANS"),
    MODALIDADE_OPERADORA("MODALIDADE_OPERADORA", "A modalidade da operadora"),
    TIPO_PLANO("TIPO_PLANO_CONTRATADO", "O tipo de plano"),
    EPOCA_ADESAO_PLANO("EPOCA_ADESAO_PLANO", "A época de adesão ao plano"),
    TIPOS_COBERTURAS_CONTRATADAS("TIPOS_COBERTURAS_CONTRATADAS", "O tipo de cobertura contratada");

    private final String chaveNoArquivo;
    private final String rotulo;

    CampoCategorico(String chaveNoArquivo, String rotulo) {
        this.chaveNoArquivo = chaveNoArquivo;
        this.rotulo = rotulo;
    }

    public String getChaveNoArquivo() {
        return chaveNoArquivo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
