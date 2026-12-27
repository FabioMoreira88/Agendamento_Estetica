package com.agendamentoestetica;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

    @Test
    void modulesOnlyUseEachOthersPublicInterfaces() {
        ApplicationModules.of(AgendamentoEsteticaApplication.class).verify();
    }
}
