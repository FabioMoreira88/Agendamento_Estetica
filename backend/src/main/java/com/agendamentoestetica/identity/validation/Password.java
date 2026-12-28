package com.agendamentoestetica.identity.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Regra para senhas novas. O tamanho protege mais do que exigir símbolos. */
@NotNull
@Size(min = 10, max = 128)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Password {

    String message() default "deve ter entre 10 e 128 caracteres";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
