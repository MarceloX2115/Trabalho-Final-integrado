package com.unifsa.nipapi.service;

import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.Predicao;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class GeradorCsvPredicoes {

    private static final byte[] BOM_UTF8 = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String SEPARADOR = ";";
    private static final String QUEBRA_DE_LINHA = "\r\n";
    private static final String SEM_PEDIDO_DE_REVISAO = "SEM_PEDIDO";
    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final List<String> CABECALHO = List.of("id", "data_hora", "usuario", "assunto", "uf", "faixa_risco",
            "probabilidade", "resultado", "versao_modelo", "status_revisao");

    public byte[] gerar(List<Predicao> predicoes, Map<Long, List<PedidoRevisao>> pedidosMaisRecentesPrimeiroPorPredicao) {
        StringBuilder conteudo = new StringBuilder();
        conteudo.append(String.join(SEPARADOR, CABECALHO)).append(QUEBRA_DE_LINHA);
        for (Predicao predicao : predicoes) {
            List<PedidoRevisao> pedidos = pedidosMaisRecentesPrimeiroPorPredicao.getOrDefault(predicao.getId(), List.of());
            String statusRevisao = pedidos.isEmpty() ? SEM_PEDIDO_DE_REVISAO : pedidos.getFirst().getStatus().name();
            conteudo.append(Stream.of(
                            String.valueOf(predicao.getId()),
                            predicao.getDataHora().format(FORMATO_DATA_HORA),
                            predicao.getUsuario().getNome(),
                            predicao.getDemanda().getAssunto(),
                            predicao.getDemanda().getUf(),
                            predicao.getFaixaRisco(),
                            formatarDecimal(predicao.getProbabilidade()),
                            predicao.getResultado().name(),
                            predicao.getVersaoModelo(),
                            statusRevisao)
                    .map(this::escapar)
                    .collect(Collectors.joining(SEPARADOR)));
            conteudo.append(QUEBRA_DE_LINHA);
        }
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        saida.writeBytes(BOM_UTF8);
        saida.writeBytes(conteudo.toString().getBytes(StandardCharsets.UTF_8));
        return saida.toByteArray();
    }

    private String formatarDecimal(BigDecimal valor) {
        DecimalFormat formato = new DecimalFormat("0.0000", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        return formato.format(valor);
    }

    private String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        String seguro = !valor.isEmpty() && "=+-@\t\r".indexOf(valor.charAt(0)) >= 0 ? "'" + valor : valor;
        if (seguro.contains(SEPARADOR) || seguro.contains("\"") || seguro.contains("\n") || seguro.contains("\r")) {
            return "\"" + seguro.replace("\"", "\"\"") + "\"";
        }
        return seguro;
    }
}
