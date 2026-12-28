package com.agendamentoestetica.sales;

import com.agendamentoestetica.scheduling.ClientArrived;
import java.util.Set;

/** Diz quais serviços o cliente já comprou antes e, por isso, ficam fora da conta do atendimento. */
public interface SessionCoverage {

    /**
     * Registra o uso das sessões, na transação da chegada.
     *
     * @return as posições dos serviços cobertos
     */
    Set<Integer> cover(ClientArrived arrival);
}
