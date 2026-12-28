package com.agendamentoestetica.whatsapp;

import java.util.List;

/**
 * @param body o texto, com as lacunas numeradas a partir de {{1}}
 * @param examples um exemplo para cada lacuna, exigido na revisão
 */
public record TemplateText(String name, String body, List<String> examples, String footer) {}
