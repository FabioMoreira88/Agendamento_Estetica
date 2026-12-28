package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Escolhe de que pacote sai cada sessão: do que vence primeiro. */
final class SessionPlan {

    /** @param position do serviço no atendimento */
    record Planned(int position, ClientPackage sold, PackageItem item, int number) {}

    private SessionPlan() {}

    static List<Planned> choose(List<UUID> serviceIds, List<ClientPackage> usable) {
        List<ClientPackage> byExpiry = usable.stream()
                .sorted(Comparator.comparing(ClientPackage::getExpiresOn).thenComparing(ClientPackage::getId))
                .toList();
        Map<UUID, Integer> taken = new HashMap<>();
        List<Planned> plan = new ArrayList<>();
        for (int position = 0; position < serviceIds.size(); position++) {
            Planned planned = chooseOne(position, serviceIds.get(position), byExpiry, taken);
            if (planned != null) {
                taken.merge(planned.item().getId(), 1, Integer::sum);
                plan.add(planned);
            }
        }
        return plan;
    }

    private static Planned chooseOne(
            int position, UUID serviceId, List<ClientPackage> byExpiry, Map<UUID, Integer> taken) {
        for (ClientPackage sold : byExpiry) {
            for (PackageItem item : sold.getItems()) {
                int already = taken.getOrDefault(item.getId(), 0);
                if (item.getServiceId().equals(serviceId) && item.getRemaining() > already) {
                    return new Planned(position, sold, item, item.getUsed() + already + 1);
                }
            }
        }
        return null;
    }
}
