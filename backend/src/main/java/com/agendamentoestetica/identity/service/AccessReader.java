package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.dto.AccessGrant;
import com.agendamentoestetica.identity.enums.RoleCode;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Lê o acesso direto do banco a cada chamada. Assim, desativar um usuário ou encerrar uma sessão vale na hora, sem
 * depender de limpar um cache.
 */
@Component
public class AccessReader {

    private static final String GRANTS =
            """
            SELECT ra.unit_id, ra.role_code,
                   ARRAY(SELECT permission_code FROM role_permission
                         WHERE role_code = ra.role_code ORDER BY permission_code) AS permissions
            """;

    private final JdbcClient jdbc;

    public AccessReader(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Vazio quando a sessão foi encerrada ou venceu, ou quando o usuário foi desativado. */
    public Optional<List<AccessGrant>> forSession(UUID sessionId, UUID userId) {
        List<Optional<AccessGrant>> rows = jdbc.sql(GRANTS
                        + """
                        FROM user_session s
                        JOIN app_user u ON u.id = s.user_id
                        LEFT JOIN role_assignment ra ON ra.user_id = u.id
                        WHERE s.id = :sessionId AND s.user_id = :userId
                          AND s.revoked_at IS NULL AND s.expires_at > now() AND u.active
                        ORDER BY ra.role_code, ra.unit_id
                        """)
                .param("sessionId", sessionId)
                .param("userId", userId)
                .query((row, index) -> Optional.ofNullable(
                        row.getString("role_code") == null ? null : toGrant(row)))
                .list();
        return rows.isEmpty()
                ? Optional.empty()
                : Optional.of(rows.stream().flatMap(Optional::stream).toList());
    }

    public List<AccessGrant> forUser(UUID userId) {
        return jdbc.sql(GRANTS + "FROM role_assignment ra WHERE ra.user_id = :userId ORDER BY ra.role_code, ra.unit_id")
                .param("userId", userId)
                .query((row, index) -> toGrant(row))
                .list();
    }

    private static AccessGrant toGrant(ResultSet row) throws SQLException {
        Array permissions = row.getArray("permissions");
        return new AccessGrant(
                row.getObject("unit_id", UUID.class),
                RoleCode.valueOf(row.getString("role_code")),
                List.of((String[]) permissions.getArray()));
    }
}
