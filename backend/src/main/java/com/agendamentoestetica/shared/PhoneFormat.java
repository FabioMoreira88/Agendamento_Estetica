package com.agendamentoestetica.shared;

/** Formatos de telefone aceitos nos cadastros. No banco ficam só os números, e as telas põem a máscara. */
public final class PhoneFormat {

    /** De empresas, que também usam números como 0800 e 4004. */
    public static final String REGEX = "\\+?[0-9 ()-]{8,20}";

    /** Em edições, texto vazio remove o telefone. */
    public static final String REGEX_OR_EMPTY = "|" + REGEX;

    public static final String MESSAGE = "deve ser um telefone com DDD";

    private static final String GAP = "[ ()-]*";
    private static final String DIGIT = "(?:[0-9]" + GAP + ")";

    /**
     * De pessoas: DDD e 9 números que começam com 9, ou DDD e 8 números de um telefone fixo. Um número de outro país
     * começa com + e o código dele.
     */
    public static final String PERSON_REGEX = GAP + "(?:\\+?55" + GAP + ")?[1-9]" + GAP + "[1-9]" + GAP
            + "(?:9" + GAP + DIGIT + "{8}|[2-5]" + GAP + DIGIT + "{7})"
            + "|\\+(?!55)[0-9 ()-]{8,19}";

    /** Em edições, texto vazio remove o telefone. */
    public static final String PERSON_REGEX_OR_EMPTY = "|" + PERSON_REGEX;

    public static final String PERSON_MESSAGE = "deve ter DDD e todos os números, como (11) 98765-4321";

    private static final int LONGEST_NATIONAL = 11;

    private PhoneFormat() {}

    /** Só os números, sem o código do Brasil. O de outro país mantém o + na frente. Texto vazio vira nulo. */
    public static String normalize(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        boolean withCountry = phone.strip().startsWith("+");
        if (digits.startsWith("55") && (withCountry || digits.length() > LONGEST_NATIONAL)) {
            return digits.substring(2);
        }
        return withCountry ? "+" + digits : digits;
    }
}
