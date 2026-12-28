package com.agendamentoestetica.scheduling.repository;

import com.agendamentoestetica.scheduling.entity.OnlineBookingSetting;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnlineBookingSettingRepository extends JpaRepository<OnlineBookingSetting, UUID> {}
