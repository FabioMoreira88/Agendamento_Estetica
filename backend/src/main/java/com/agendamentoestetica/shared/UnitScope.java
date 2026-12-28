package com.agendamentoestetica.shared;

import java.util.Set;
import java.util.UUID;

/**
 * Unidades em que o usuário atual tem uma permissão.
 *
 * @param everywhere vale na empresa inteira, inclusive para registros que não pertencem a uma unidade
 * @param unitIds unidades permitidas, quando não vale em todas
 */
public record UnitScope(boolean everywhere, Set<UUID> unitIds) {

    public static final UnitScope EVERYWHERE = new UnitScope(true, Set.of());

    public boolean isEmpty() {
        return !everywhere && unitIds.isEmpty();
    }

    /** Um registro sem unidade ({@code null}) só está ao alcance de quem tem a permissão em todas. */
    public boolean includes(UUID unitId) {
        return everywhere || (unitId != null && unitIds.contains(unitId));
    }
}
