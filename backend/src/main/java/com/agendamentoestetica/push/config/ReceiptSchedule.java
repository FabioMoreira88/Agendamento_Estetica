package com.agendamentoestetica.push.config;

import com.agendamentoestetica.push.service.ReceiptService;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Nos testes fica desligado, e cada um chama o que precisa. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.notifications.scheduled", matchIfMissing = true)
public class ReceiptSchedule {

    private final ReceiptService receipts;

    public ReceiptSchedule(ReceiptService receipts) {
        this.receipts = receipts;
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT1M")
    public void check() {
        receipts.check(Instant.now());
    }
}
