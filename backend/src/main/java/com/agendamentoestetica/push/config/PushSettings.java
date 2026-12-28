package com.agendamentoestetica.push.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/** @param accessToken acesso da conta do Expo. Com ele, só este servidor consegue avisar os celulares */
@ConfigurationProperties("app.push")
public record PushSettings(String apiUrl, String accessToken) {

    public boolean isComplete() {
        return StringUtils.hasText(accessToken);
    }

    @Override
    public String toString() {
        return "PushSettings[***]";
    }
}
