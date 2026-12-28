package com.agendamentoestetica.health.service;

import com.agendamentoestetica.client.ClientRecords;
import com.agendamentoestetica.health.repository.HealthRecordRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HealthClientRecords implements ClientRecords {

    private final HealthRecordRepository records;

    public HealthClientRecords(HealthRecordRepository records) {
        this.records = records;
    }

    @Override
    public boolean has(UUID clientId) {
        return records.existsByClientId(clientId);
    }
}
