package com.agendamentoestetica.shared;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.Locale;

/** Busca por trecho que ignora acentos e maiúsculas, para que "joao" encontre "João". */
public final class TextSearch {

    private TextSearch() {}

    public static Predicate contains(CriteriaBuilder cb, Expression<String> text, String search) {
        return cb.like(plain(cb, text), plain(cb, cb.literal("%" + escape(search.strip()) + "%")), '\\');
    }

    private static Expression<String> plain(CriteriaBuilder cb, Expression<String> text) {
        return cb.function("unaccent", String.class, cb.lower(text));
    }

    private static String escape(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
