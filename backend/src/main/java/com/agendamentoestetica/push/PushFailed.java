package com.agendamentoestetica.push;

import com.agendamentoestetica.push.enums.PushResult;
import java.util.UUID;

/** Um aviso aceito não chegou a nenhum dos aparelhos. */
public record PushFailed(UUID id, PushResult result) {}
