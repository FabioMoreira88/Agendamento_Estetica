package com.agendamentoestetica.client.validation;

/** Números de um texto digitado com pontuação. */
public final class Digits {

    private static final int LONGEST_NATIONAL_PHONE = 11;

    private Digits() {}

    public static String only(String text) {
        return text.replaceAll("[^0-9]", "");
    }

    /** Telefone com DDD e sem o código do Brasil, para que +55 11 9... e (11) 9... sejam o mesmo número. */
    public static String ofPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = only(phone);
        return digits.length() > LONGEST_NATIONAL_PHONE && digits.startsWith("55") ? digits.substring(2) : digits;
    }
}
