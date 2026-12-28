package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.catalog.ServiceCatalog;
import com.agendamentoestetica.catalog.ServiceSummary;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.dto.ClientPackageDtos;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageItem;
import com.agendamentoestetica.packages.entity.PackageSession;
import com.agendamentoestetica.packages.entity.PackageTemplate;
import com.agendamentoestetica.packages.entity.TemplateItem;
import com.agendamentoestetica.packages.enums.PackageStatus;
import com.agendamentoestetica.packages.mapper.ClientPackageMapper;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import com.agendamentoestetica.packages.repository.PackageSessionRepository;
import com.agendamentoestetica.packages.repository.PackageTemplateRepository;
import com.agendamentoestetica.packages.specification.ClientPackageFilter;
import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.PackageSales;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Venda, prorrogação e cancelamento dos pacotes dos clientes. */
@Service
public class ClientPackageService {

    static final String ENTITY_TYPE = "client_package";

    private final ClientPackageRepository packages;
    private final PackageSessionRepository sessions;
    private final PackageTemplateRepository templates;
    private final PackageSales sales;
    private final ServiceCatalog catalog;
    private final ClientDirectory clients;
    private final UnitDirectory units;
    private final ClientPackageMapper mapper;
    private final AuditTrail audit;

    public ClientPackageService(
            ClientPackageRepository packages,
            PackageSessionRepository sessions,
            PackageTemplateRepository templates,
            PackageSales sales,
            ServiceCatalog catalog,
            ClientDirectory clients,
            UnitDirectory units,
            ClientPackageMapper mapper,
            AuditTrail audit) {
        this.packages = packages;
        this.sessions = sessions;
        this.templates = templates;
        this.sales = sales;
        this.catalog = catalog;
        this.clients = clients;
        this.units = units;
        this.mapper = mapper;
        this.audit = audit;
    }

    /** Os ativos começam pelo que vence antes. Os demais, pela venda mais nova. */
    @Transactional(readOnly = true)
    public PageResponse<ClientPackageDtos.Response> list(ClientPackageFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(PackagePermissions.SELL);
        Sort sort = filter.status() == PackageStatus.ACTIVE
                ? Sort.by("expiresOn", "id")
                : Sort.by(Sort.Direction.DESC, "soldOn", "id");
        Page<ClientPackage> found =
                packages.findAll(filter.toSpecification(scope, units.findAll()), PageRequest.of(page, size, sort));
        Map<UUID, ClientPackageDtos.Response> responses = toResponses(found.getContent());
        return PageResponse.of(found, sold -> responses.get(sold.getId()));
    }

    /** Os pacotes de quem chama, dos mais novos para os mais antigos. */
    @Transactional(readOnly = true)
    public List<ClientPackageDtos.Response> listOwn() {
        List<ClientPackage> own = packages.findByClientIdInOrderBySoldOnDescIdDesc(
                clients.requireOwn().ids());
        Map<UUID, ClientPackageDtos.Response> responses = toResponses(own);
        return own.stream().map(sold -> responses.get(sold.getId())).toList();
    }

    private Map<UUID, ClientPackageDtos.Response> toResponses(List<ClientPackage> found) {
        return mapper.toResponses(
                found, sales.findByPackages(found.stream().map(ClientPackage::getId).toList()));
    }

    /** Quem vende em uma unidade também atende clientes que compraram em outra. */
    @Transactional(readOnly = true)
    public ClientPackageDtos.DetailsResponse get(UUID id) {
        CurrentUser.requireScope(PackagePermissions.SELL);
        ClientPackage sold = packages.findById(id).orElseThrow(ClientPackageService::notFound);
        return respond(sold, sales.findByPackages(List.of(id)).getFirst());
    }

    @Transactional
    public ClientPackageDtos.DetailsResponse sell(ClientPackageDtos.SellRequest request) {
        UnitScope scope = CurrentUser.requireScope(PackagePermissions.SELL);
        UnitSummary unit = units.findActive().stream()
                .filter(active -> active.id().equals(request.unitId()) && scope.includes(active.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Unidade não encontrada."));
        ClientPackage previous = packages.findByRequestId(request.requestId()).orElse(null);
        if (previous != null) {
            if (!previous.getUnitId().equals(request.unitId())
                    || !previous.getClientId().equals(request.clientId())
                    || !previous.getTemplateId().equals(request.templateId())) {
                throw reusedRequest();
            }
            return get(previous.getId());
        }
        if (clients.findByIds(List.of(request.clientId())).stream().noneMatch(ClientSummary::active)) {
            throw ApiException.invalid("Escolha um cliente ativo.");
        }
        PackageTemplate template = templates
                .findById(request.templateId())
                .filter(PackageTemplate::isActive)
                .orElseThrow(() -> ApiException.invalid("Escolha um pacote ativo."));
        Map<UUID, ServiceSummary> services = catalog
                .findByIds(template.getItems().stream()
                        .map(TemplateItem::getServiceId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ServiceSummary::id, Function.identity()));
        if (!services.values().stream().allMatch(ServiceSummary::active)) {
            throw ApiException.conflict("Um dos serviços deste pacote foi desativado. Mude o pacote antes de vender.");
        }
        ClientPackage sold = new ClientPackage(
                unit.id(),
                request.clientId(),
                template,
                template.getItems().stream()
                        .map(item -> new PackageItem(
                                item.getPosition(),
                                item.getServiceId(),
                                services.get(item.getServiceId()).name(),
                                item.getSessions()))
                        .toList(),
                request.requestId(),
                LocalDate.now(ZoneId.of(unit.timeZone())),
                CurrentUser.id().orElseThrow());
        try {
            packages.saveAndFlush(sold);
        } catch (DataIntegrityViolationException ex) {
            // O mesmo código chegou ao mesmo tempo em outro pedido.
            throw reusedRequest();
        }
        ChargedSale sale = sales.open(
                sold.getId(),
                sold.getUnitId(),
                sold.getClientId(),
                template.getItems().stream()
                        .map(item -> new PackageSales.PackagedService(
                                item.getServiceId(),
                                "%s (%s)".formatted(
                                        services.get(item.getServiceId()).name(), countSessions(item.getSessions())),
                                item.getPrice()))
                        .toList());
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("package", sold.getName());
        values.put("total", sale.total());
        values.put("expiresOn", sold.getExpiresOn());
        record("client_package.sold", sold, AuditChanges.created(values));
        return respond(sold, sale);
    }

    @Transactional
    public ClientPackageDtos.DetailsResponse extend(UUID id, ClientPackageDtos.ExtendRequest request) {
        ChargedSale sale = lock(id);
        ClientPackage sold = requireManaged(id, request.version());
        LocalDate before = sold.getExpiresOn();
        if (request.expiresOn().isBefore(LocalDate.now(zoneOf(sold)))) {
            throw ApiException.invalid("A nova validade não pode estar no passado.");
        }
        sold.extend(request.expiresOn(), request.reason().strip(), CurrentUser.id().orElseThrow());
        packages.flush();
        record(
                "client_package.extended",
                sold,
                Map.of("expiresOn", new AuditEntry.Change(before, sold.getExpiresOn())));
        return respond(sold, sale);
    }

    /** O cliente paga só o que usou. O que passou disso vira crédito dele. */
    @Transactional
    public ClientPackageDtos.DetailsResponse cancel(UUID id, ClientPackageDtos.CancelRequest request) {
        ChargedSale sale = lock(id);
        ClientPackage sold = requireManaged(id, request.version());
        String reason = request.reason().strip();
        sold.cancel(reason, CurrentUser.id().orElseThrow());
        packages.flush();
        ClientPackageDtos.CancellationPreview outcome =
                calculateCancellation(sale, sessions.findByPackageIdOrderByCreatedAtAscIdAsc(id));
        if (outcome.credit().compareTo(request.expectedCredit()) != 0) {
            throw ApiException.conflict("O valor do crédito mudou. Atualize a página e confira.");
        }
        ChargedSale closed = sales.cancel(id, outcome.used(), "Cancelamento do pacote: " + reason);
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("package", sold.getName());
        values.put("credit", outcome.credit());
        record("client_package.cancelled", sold, AuditChanges.created(values));
        return respond(sold, closed);
    }

    private static ClientPackageDtos.CancellationPreview calculateCancellation(
            ChargedSale sale, List<PackageSession> used) {
        BigDecimal value = used.stream()
                .map(PackageSession::getValue)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        BigDecimal difference = sale.paid().subtract(value);
        BigDecimal none = BigDecimal.ZERO.setScale(2);
        return new ClientPackageDtos.CancellationPreview(
                value, difference.max(none), difference.negate().max(none));
    }

    /** A conta é travada antes de o pacote ser lido, como na chegada do cliente. */
    private ChargedSale lock(UUID id) {
        CurrentUser.requireScope(PackagePermissions.MANAGE);
        return sales.findForChange(id).orElseThrow(ClientPackageService::notFound);
    }

    private ClientPackage requireManaged(UUID id, long version) {
        UnitScope scope = CurrentUser.requireScope(PackagePermissions.MANAGE);
        ClientPackage sold = packages.findById(id).orElseThrow(ClientPackageService::notFound);
        if (!scope.includes(sold.getUnitId())) {
            throw ApiException.forbidden("Só a gerência da unidade que vendeu pode mudar este pacote.");
        }
        sold.requireVersion(version);
        return sold;
    }

    private ClientPackageDtos.DetailsResponse respond(ClientPackage sold, ChargedSale sale) {
        List<PackageSession> used = sessions.findByPackageIdOrderByCreatedAtAscIdAsc(sold.getId());
        boolean cancellable = sold.getCancelledAt() == null && sold.getRemaining() > 0;
        return mapper.toDetails(sold, sale, used, cancellable ? calculateCancellation(sale, used) : null);
    }

    private ZoneId zoneOf(ClientPackage sold) {
        return ZoneId.of(units.findByIds(List.of(sold.getUnitId())).getFirst().timeZone());
    }

    private void record(String action, ClientPackage sold, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, sold.getId(), sold.getUnitId(), changes));
    }

    private static String countSessions(int sessions) {
        return sessions == 1 ? "1 sessão" : sessions + " sessões";
    }

    private static ApiException notFound() {
        return ApiException.notFound("Pacote não encontrado.");
    }

    private static ApiException reusedRequest() {
        return ApiException.conflict("Este pedido já foi usado em outra venda.");
    }
}
