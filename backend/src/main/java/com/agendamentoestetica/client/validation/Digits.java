package com.agendamentoestetica.client.validation;

import java.util.List;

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

    /** Telefone com o código do país. Sem ele, o número é do Brasil. */
    public static String international(String phone) {
        String digits = only(phone);
        return phone.strip().startsWith("+") || digits.length() > LONGEST_NATIONAL_PHONE ? digits : "55" + digits;
    }

    /** O WhatsApp ainda identifica muitos celulares do Brasil sem o nono dígito. */
    public static List<String> mobileVariants(String phone) {
        String digits = ofPhone(phone);
        boolean oldMobile = digits.length() == LONGEST_NATIONAL_PHONE - 1 && digits.charAt(2) >= '6';
        return oldMobile ? List.of(digits, digits.substring(0, 2) + "9" + digits.substring(2)) : List.of(digits);
    }
}
