package com.agendamentoestetica.packages;

import java.util.List;

/**
 * O valor de sessões já usadas, ou o que foi pago do pacote delas, mudou. É publicado dentro da transação da mudança:
 * se quem escuta falhar, ela também não é gravada.
 */
public record SessionsChanged(List<ChargedSession> sessions) {}
