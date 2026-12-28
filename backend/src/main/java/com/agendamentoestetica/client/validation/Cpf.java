package com.agendamentoestetica.client.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** CPF com ou sem pontuação e com dígitos verificadores corretos. Texto vazio é aceito, para remover o CPF. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Cpf.Validator.class)
public @interface Cpf {

    String message() default "deve ser um CPF válido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<Cpf, String> {

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null || value.isEmpty()) {
                return true;
            }
            if (!value.matches("\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}")) {
                return false;
            }
            String digits = Digits.only(value);
            boolean repeated = digits.chars().distinct().count() == 1;
            return !repeated && checkDigit(digits, 9) == digits.charAt(9) && checkDigit(digits, 10) == digits.charAt(10);
        }

        private static char checkDigit(String digits, int length) {
            int sum = 0;
            for (int i = 0; i < length; i++) {
                sum += (digits.charAt(i) - '0') * (length + 1 - i);
            }
            int rest = sum * 10 % 11;
            return (char) ('0' + (rest == 10 ? 0 : rest));
        }
    }
}
