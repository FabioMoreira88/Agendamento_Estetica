package com.agendamentoestetica.identity;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** Consulta de sessões para os demais módulos. */
public interface SessionDirectory {

    /** A sessão da chamada atual. */
    UUID requireCurrentId();

    /**
     * As que ninguém encerrou. As vencidas entram, porque vencer não é sair: a pessoa só ficou um tempo sem abrir o
     * aplicativo.
     */
    Set<UUID> findNotEnded(Collection<UUID> ids);
}
