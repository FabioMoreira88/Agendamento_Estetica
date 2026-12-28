package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.dto.ConsentDtos;
import com.agendamentoestetica.client.entity.ClientAccount;
import com.agendamentoestetica.client.entity.ClientConsent;
import com.agendamentoestetica.client.entity.ConsentTerm;
import com.agendamentoestetica.client.enums.ConsentType;
import com.agendamentoestetica.client.repository.ClientAccountRepository;
import com.agendamentoestetica.client.repository.ClientConsentRepository;
import com.agendamentoestetica.client.repository.ConsentTermRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsentService {

    private final ConsentTermRepository terms;
    private final ClientConsentRepository consents;
    private final ClientService clients;
    private final ClientAccountRepository accounts;
    private final AuditTrail audit;

    public ConsentService(
            ConsentTermRepository terms,
            ClientConsentRepository consents,
            ClientService clients,
            ClientAccountRepository accounts,
            AuditTrail audit) {
        this.terms = terms;
        this.consents = consents;
        this.clients = clients;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ConsentDtos.TermResponse> currentTerms() {
        return terms.findCurrent().stream().map(ConsentService::toResponse).toList();
    }

    @Transactional
    public ConsentDtos.TermResponse publish(ConsentDtos.PublishTermRequest request) {
        int version = terms.findFirstByTypeOrderByVersionDesc(request.type())
                .map(ConsentTerm::getVersion)
                .orElse(0);
        ConsentTerm term = terms.saveAndFlush(
                new ConsentTerm(request.type(), version + 1, request.body().strip(), userId()));
        audit.record(new AuditEntry(
                "consent_term.published", "consent_term", term.getId(), null, AuditChanges.created(state(term))));
        return toResponse(term);
    }

    @Transactional(readOnly = true)
    public List<ConsentDtos.ConsentResponse> list(UUID clientId) {
        CurrentUser.requireScope(ClientService.READ);
        clients.find(clientId);
        return consents.findByClientIdOrderByGrantedAtDesc(clientId).stream()
                .map(ConsentService::toResponse)
                .toList();
    }

    @Transactional
    public ConsentDtos.ConsentResponse grant(UUID clientId, UUID termId) {
        CurrentUser.requireScope(ClientService.MANAGE);
        clients.find(clientId);
        return accept(clientId, termId);
    }

    /** Os termos atuais e o que o próprio cliente aceitou de cada um. */
    @Transactional(readOnly = true)
    public List<ConsentDtos.OwnConsentResponse> own() {
        Map<ConsentType, ClientConsent> active = consents.findByClientIdOrderByGrantedAtDesc(ownClientId()).stream()
                .filter(consent -> consent.getRevokedAt() == null)
                .collect(Collectors.toMap(consent -> consent.getTerm().getType(), Function.identity()));
        return terms.findCurrent().stream()
                .map(term -> toOwnResponse(term, active.get(term.getType())))
                .toList();
    }

    @Transactional
    public ConsentDtos.ConsentResponse acceptOwn(UUID termId) {
        return accept(ownClientId(), termId);
    }

    @Transactional
    public ConsentDtos.ConsentResponse revokeOwn(UUID consentId) {
        return withdraw(ownClientId(), consentId);
    }

    private UUID ownClientId() {
        return accounts.findByUserIdOrderByLinkedAtAsc(CurrentUser.requireClient()).stream()
                .filter(ClientAccount::isMain)
                .map(ClientAccount::getClientId)
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Cadastro não encontrado."));
    }

    private ConsentDtos.ConsentResponse accept(UUID clientId, UUID termId) {
        ConsentTerm term = terms.findById(termId).orElseThrow(() -> ApiException.notFound("Termo não encontrado."));
        ConsentTerm current =
                terms.findFirstByTypeOrderByVersionDesc(term.getType()).orElseThrow();
        if (!current.getId().equals(termId)) {
            throw ApiException.conflict("Este termo tem uma versão mais nova. Mostre o texto atual ao cliente.");
        }
        consents.findByClientIdAndTypeAndRevokedAtIsNull(clientId, term.getType())
                .ifPresent(active -> {
                    if (active.getTerm().getId().equals(termId)) {
                        throw ApiException.conflict("O cliente já aceitou esta versão do termo.");
                    }
                    active.revoke(userId());
                    consents.flush();
                });
        ClientConsent consent = consents.saveAndFlush(new ClientConsent(clientId, term, userId()));
        record("client.consent_granted", consent);
        return toResponse(consent);
    }

    @Transactional
    public ConsentDtos.ConsentResponse revoke(UUID clientId, UUID consentId) {
        CurrentUser.requireScope(ClientService.MANAGE);
        return withdraw(clientId, consentId);
    }

    private ConsentDtos.ConsentResponse withdraw(UUID clientId, UUID consentId) {
        ClientConsent consent = consents.findById(consentId)
                .filter(found -> found.getClientId().equals(clientId))
                .orElseThrow(() -> ApiException.notFound("Consentimento não encontrado."));
        if (consent.getRevokedAt() != null) {
            throw ApiException.conflict("Este consentimento já foi retirado.");
        }
        consent.revoke(userId());
        record("client.consent_revoked", consent);
        return toResponse(consent);
    }

    private void record(String action, ClientConsent consent) {
        audit.record(new AuditEntry(
                action, "client", consent.getClientId(), null, AuditChanges.created(state(consent.getTerm()))));
    }

    private static Map<String, Object> state(ConsentTerm term) {
        return Map.of("consentType", term.getType(), "termVersion", term.getVersion());
    }

    private static UUID userId() {
        return CurrentUser.id().orElseThrow();
    }

    private static ConsentDtos.TermResponse toResponse(ConsentTerm term) {
        return new ConsentDtos.TermResponse(
                term.getId(), term.getType(), term.getVersion(), term.getBody(), term.getPublishedAt());
    }

    private static ConsentDtos.OwnConsentResponse toOwnResponse(ConsentTerm term, ClientConsent accepted) {
        return new ConsentDtos.OwnConsentResponse(
                toResponse(term),
                accepted == null ? null : accepted.getId(),
                accepted == null ? null : accepted.getGrantedAt(),
                accepted != null && !accepted.getTerm().getId().equals(term.getId()));
    }

    private static ConsentDtos.ConsentResponse toResponse(ClientConsent consent) {
        ConsentTerm term = consent.getTerm();
        return new ConsentDtos.ConsentResponse(
                consent.getId(), term.getType(), term.getVersion(), consent.getGrantedAt(), consent.getRevokedAt());
    }
}
