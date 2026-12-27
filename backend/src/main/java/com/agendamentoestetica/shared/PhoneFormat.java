package com.agendamentoestetica.shared;

/** Formato de telefone aceito em todos os cadastros. */
public final class PhoneFormat {

    public static final String REGEX = "\\+?[0-9 ()-]{8,20}";

    /** Em edições, texto vazio remove o telefone. */
    public static final String REGEX_OR_EMPTY = "|" + REGEX;

    public static final String MESSAGE = "deve ser um telefone com DDD";

    private PhoneFormat() {}
}
