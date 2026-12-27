package com.agendamentoestetica.identity.internal;

/** Perfis fixos do sistema. As permissões de cada um ficam no banco. */
enum RoleCode {
    ADMIN,
    MANAGER,
    RECEPTIONIST,
    PROFESSIONAL,
    CLIENT;

    /** Administrador e Cliente não se restringem a uma unidade. */
    boolean isCompanyWide() {
        return this == ADMIN || this == CLIENT;
    }

    /** Só um administrador pode criar, editar ou promover alguém com estes perfis. */
    boolean isPrivileged() {
        return this == ADMIN || this == MANAGER;
    }
}
