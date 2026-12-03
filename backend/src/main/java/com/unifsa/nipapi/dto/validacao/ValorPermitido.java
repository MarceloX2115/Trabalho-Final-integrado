package com.unifsa.nipapi.dto.validacao;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ValorPermitidoValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValorPermitido {

    CampoCategorico value();

    String message() default "Valor fora da lista de valores aceitos";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
