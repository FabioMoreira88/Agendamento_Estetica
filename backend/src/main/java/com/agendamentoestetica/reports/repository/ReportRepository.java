package com.agendamentoestetica.reports.repository;

import com.agendamentoestetica.reports.enums.ReportType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Executa as consultas dos relatórios. Só lê. */
@Repository
public class ReportRepository {

    private final JdbcClient jdbc;
    private final Map<ReportType, String> sql = new ConcurrentHashMap<>();

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @param parameters um filtro que não foi usado vem como nulo */
    public List<List<Object>> find(ReportQuery query, Map<String, ?> parameters, int limit) {
        return jdbc.sql(sql.computeIfAbsent(query.type(), ReportRepository::load) + "LIMIT " + limit)
                .params(parameters)
                .query((row, number) -> read(row, query.columns()))
                .list();
    }

    /** Cada consulta fica em um arquivo com o nome do relatório. */
    private static String load(ReportType type) {
        try {
            return new ClassPathResource("reports/" + type.name().toLowerCase(Locale.ROOT) + ".sql")
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static List<Object> read(ResultSet row, List<ReportQuery.Column> columns) throws SQLException {
        List<Object> values = new ArrayList<>();
        for (int index = 1; index <= columns.size(); index++) {
            values.add(
                    switch (columns.get(index - 1).kind()) {
                        case TEXT -> row.getString(index);
                        case DATE -> row.getObject(index, LocalDate.class);
                        case DATE_TIME -> row.getObject(index, LocalDateTime.class);
                        case MONEY, QUANTITY, PERCENT -> row.getBigDecimal(index);
                    });
        }
        return values;
    }
}
