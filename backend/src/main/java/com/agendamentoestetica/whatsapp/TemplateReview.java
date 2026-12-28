package com.agendamentoestetica.whatsapp;

import com.agendamentoestetica.whatsapp.enums.TemplateStatus;

/**
 * @param marketing se a Meta classificou o texto como divulgação, que custa mais e o cliente pode recusar
 * @param reason código da recusa, ou nulo
 */
public record TemplateReview(TemplateStatus status, boolean marketing, String reason) {}
