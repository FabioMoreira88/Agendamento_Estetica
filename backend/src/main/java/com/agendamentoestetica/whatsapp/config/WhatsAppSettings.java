package com.agendamentoestetica.whatsapp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * @param phoneNumberId identificador, na Meta, do número que envia
 * @param accountId identificador da conta do WhatsApp Business, dona dos textos
 * @param token acesso permanente de um usuário do sistema
 * @param appSecret chave do aplicativo na Meta, que assina os avisos de entrega
 * @param verifyToken senha escolhida por nós e repetida no cadastro do webhook
 */
@ConfigurationProperties("app.whatsapp")
public record WhatsAppSettings(
        String apiUrl,
        String phoneNumberId,
        String accountId,
        String token,
        String appSecret,
        String verifyToken) {

    /** Sem a chave não haveria como saber que uma mensagem falhou, nem atender a quem não quer mais receber. */
    public boolean isComplete() {
        return StringUtils.hasText(phoneNumberId)
                && StringUtils.hasText(accountId)
                && StringUtils.hasText(token)
                && StringUtils.hasText(appSecret)
                && StringUtils.hasText(verifyToken);
    }

    @Override
    public String toString() {
        return "WhatsAppSettings[***]";
    }
}
