package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.AccountClosing;
import com.agendamentoestetica.identity.ClientSignedUp;
import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.dto.AuthDtos;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.CodePurpose;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.RoleAssignmentRepository;
import com.agendamentoestetica.identity.repository.UserSessionRepository;
import com.agendamentoestetica.mail.Mail;
import com.agendamentoestetica.mail.Mailer;
import com.agendamentoestetica.mail.enums.MailResult;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Conta que o próprio cliente cria, recupera e exclui. Nos pedidos de código, a resposta é a mesma com ou sem conta, e
 * sempre sai um e-mail. Assim, só quem lê o e-mail descobre se há um cadastro.
 */
@Service
public class ClientAccountService {

    private final AppUserRepository users;
    private final RoleAssignmentRepository assignments;
    private final UserSessionRepository sessions;
    private final EmailCodes codes;
    private final AttemptLimiter attempts;
    private final PasswordService passwords;
    private final PasswordEncoder encoder;
    private final Mailer mailer;
    private final AuditTrail audit;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;
    private final AuthProperties properties;

    public ClientAccountService(
            AppUserRepository users,
            RoleAssignmentRepository assignments,
            UserSessionRepository sessions,
            EmailCodes codes,
            AttemptLimiter attempts,
            PasswordService passwords,
            PasswordEncoder encoder,
            Mailer mailer,
            AuditTrail audit,
            ApplicationEventPublisher events,
            TransactionTemplate transaction,
            AuthProperties properties) {
        this.users = users;
        this.assignments = assignments;
        this.sessions = sessions;
        this.codes = codes;
        this.attempts = attempts;
        this.passwords = passwords;
        this.encoder = encoder;
        this.mailer = mailer;
        this.audit = audit;
        this.events = events;
        this.transaction = transaction;
        this.properties = properties;
    }

    /** Fora de transação, para não segurar uma conexão durante a conversa com o servidor de e-mail. */
    public void requestSignup(String email, String address) {
        attempts.countCodeRequest(email, address);
        if (users.findByEmail(email).isPresent()) {
            send(email, "Você já tem uma conta", """
                    Alguém pediu para criar uma conta com este e-mail, mas ela já existe.

                    Se foi você, entre com a sua senha ou use a opção de recuperar a senha.
                    Se não foi, ignore esta mensagem.
                    """);
            return;
        }
        send(email, "Confirme o seu e-mail", codeText(
                "Use este código para criar a sua conta:", codes.issue(CodePurpose.SIGNUP, email)));
    }

    /** @return o id da conta criada */
    public UUID signUp(AuthDtos.ConfirmSignupRequest request, String address) {
        String email = request.email().strip();
        attempts.countCodeUse(address);
        // Antes de gastar o código, porque o Argon2 pode falhar por falta de memória.
        String hash = encoder.encode(request.password());
        requireCode(CodePurpose.SIGNUP, email, request.code());
        try {
            return transaction.execute(status -> create(request, email, hash));
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("Já existe uma conta com este e-mail.");
        }
    }

    private UUID create(AuthDtos.ConfirmSignupRequest request, String email, String passwordHash) {
        AppUser user = new AppUser(request.name().strip(), email, request.phone());
        user.setPasswordHash(passwordHash);
        UUID id = users.saveAndFlush(user).getId();
        assignments.save(new RoleAssignment(id, RoleCode.CLIENT, null));
        audit.recordAs(id, new AuditEntry("auth.account_created", "user", id, null, Map.of()));
        events.publishEvent(new ClientSignedUp(id, user.getName(), email, user.getPhone()));
        return id;
    }

    /** A equipe continua recuperando a senha com o link da gerência, porque a conta dela dá acesso a muito mais. */
    public void requestPasswordReset(String email, String address) {
        attempts.countCodeRequest(email, address);
        AppUser user = users.findByEmail(email).filter(AppUser::isActive).orElse(null);
        if (user == null) {
            send(email, "Não encontramos a sua conta", """
                    Alguém pediu para recuperar a senha deste e-mail, mas não há conta ativa com ele.

                    Se foi você, confira se usou outro e-mail. Se não foi, ignore esta mensagem.
                    """);
        } else if (!isClientOnly(user.getId())) {
            send(email, "Peça um link para trocar a senha", """
                    Alguém pediu para recuperar a senha da sua conta.

                    A sua conta é da equipe. Peça à gerência um link para definir outra senha.
                    Se não foi você, ignore esta mensagem.
                    """);
        } else {
            send(email, "Recupere a sua senha", codeText(
                    "Use este código para definir outra senha:", codes.issue(CodePurpose.PASSWORD_RESET, email)));
        }
    }

    public void resetPassword(AuthDtos.ConfirmPasswordResetRequest request, String address) {
        String email = request.email().strip();
        attempts.countCodeUse(address);
        requireCode(CodePurpose.PASSWORD_RESET, email, request.code());
        AppUser user = users.findByEmail(email)
                .filter(found -> found.isActive() && isClientOnly(found.getId()))
                .orElseThrow(ClientAccountService::invalidCode);
        passwords.reset(user.getId(), request.password());
    }

    /** Apaga o nome, o e-mail e o telefone. A linha fica porque a auditoria e os agendamentos apontam para ela. */
    @Transactional
    public void close(UUID userId, String password) {
        AppUser user = users.findById(userId).orElseThrow();
        if (!isClientOnly(userId)) {
            throw ApiException.forbidden("Só a conta de um cliente pode ser excluída por aqui. Fale com a gerência.");
        }
        passwords.requireCurrent(user, password);
        events.publishEvent(new AccountClosing(userId));
        user.close();
        sessions.revokeAll(userId, null);
        audit.record(new AuditEntry("auth.account_closed", "user", userId, null, Map.of()));
    }

    private boolean isClientOnly(UUID userId) {
        List<RoleAssignment> roles = assignments.findByUserId(userId);
        return !roles.isEmpty() && roles.stream().allMatch(role -> role.getRole() == RoleCode.CLIENT);
    }

    private void requireCode(CodePurpose purpose, String email, String code) {
        if (!codes.use(purpose, email, code)) {
            throw invalidCode();
        }
    }

    private String codeText(String intro, String code) {
        return """
                %s

                %s

                Ele vale por %d minutos. Não passe este código a ninguém, nem a quem disser que é da equipe.
                Se você não pediu, ignore esta mensagem.
                """.formatted(intro, code, properties.codeTtl().toMinutes());
    }

    private void send(String email, String subject, String text) {
        MailResult result = mailer.send(new Mail(UUID.randomUUID(), properties.appName(), email, subject, text));
        if (result == MailResult.ADDRESS_REJECTED) {
            throw ApiException.invalid("Não foi possível enviar para este e-mail. Confira o endereço.");
        }
        if (result != MailResult.SENT) {
            throw new ApiException(
                    ErrorCode.EMAIL_UNAVAILABLE, "Não conseguimos enviar o e-mail agora. Tente de novo mais tarde.");
        }
    }

    private static ApiException invalidCode() {
        return new ApiException(ErrorCode.INVALID_CODE, "O código está errado ou venceu. Confira ou peça outro.");
    }
}
