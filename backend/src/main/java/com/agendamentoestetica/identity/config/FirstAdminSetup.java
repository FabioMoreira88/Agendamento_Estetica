package com.agendamentoestetica.identity.config;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.RoleAssignmentRepository;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/** Cria o primeiro administrador a partir do ambiente. Depois que existe um, as variáveis são ignoradas. */
@Component
public class FirstAdminSetup implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminSetup.class);

    private final AppUserRepository users;
    private final RoleAssignmentRepository assignments;
    private final PasswordEncoder encoder;
    private final AuditTrail audit;
    private final String name;
    private final String email;
    private final String password;

    public FirstAdminSetup(
            AppUserRepository users,
            RoleAssignmentRepository assignments,
            PasswordEncoder encoder,
            AuditTrail audit,
            @Value("${app.first-admin.name}") String name,
            @Value("${app.first-admin.email}") String email,
            @Value("${app.first-admin.password}") String password) {
        this.users = users;
        this.assignments = assignments;
        this.encoder = encoder;
        this.audit = audit;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (assignments.existsByRole(RoleCode.ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.warn("Não há administrador. Defina ADMIN_EMAIL e ADMIN_PASSWORD e reinicie a API");
            return;
        }
        Assert.isTrue(
                password.length() >= 10 && password.length() <= 128,
                "ADMIN_PASSWORD deve ter entre 10 e 128 caracteres");
        AppUser admin = new AppUser(name, email.strip(), null);
        admin.setPasswordHash(encoder.encode(password));
        users.saveAndFlush(admin);
        assignments.save(new RoleAssignment(admin.getId(), RoleCode.ADMIN, null));
        audit.record(new AuditEntry("user.created", "user", admin.getId(), null, Map.of()));
        log.info("Primeiro administrador criado");
    }
}
