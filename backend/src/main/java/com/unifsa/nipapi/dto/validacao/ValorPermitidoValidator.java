package com.unifsa.nipapi.dto.validacao;

import com.unifsa.nipapi.service.ValoresValidosService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;

public class ValorPermitidoValidator implements ConstraintValidator<ValorPermitido, String> {

    private static final int QUANTIDADE_MAXIMA_PARA_LISTAR = 14;

    private final ValoresValidosService valoresValidosService;
    private CampoCategorico campo;

    public ValorPermitidoValidator(ValoresValidosService valoresValidosService) {
        this.valoresValidosService = valoresValidosService;
    }

    @Override
    public void initialize(ValorPermitido anotacao) {
        this.campo = anotacao.value();
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank() || valoresValidosService.aceita(campo, valor)) {
            return true;
        }
        contexto.disableDefaultConstraintViolation();
        contexto.buildConstraintViolationWithTemplate(escaparTemplate(mensagem()))
                .addConstraintViolation();
        return false;
    }

    private String mensagem() {
        List<String> valores = valoresValidosService.valores(campo);
        if (valores.size() <= QUANTIDADE_MAXIMA_PARA_LISTAR) {
            return campo.getRotulo() + " deve ser um destes valores: " + String.join("; ", valores);
        }
        return campo.getRotulo() + " deve ser um dos " + valores.size() + " valores aceitos pelo modelo, escrito por "
                + "completo (ex.: '" + valores.getFirst() + "')";
    }

    private String escaparTemplate(String texto) {
        return texto.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}").replace("$", "\\$");
    }
}
