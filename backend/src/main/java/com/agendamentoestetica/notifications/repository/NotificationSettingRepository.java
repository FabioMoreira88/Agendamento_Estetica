package com.agendamentoestetica.notifications.repository;

import com.agendamentoestetica.notifications.entity.NotificationSetting;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationSettingRepository extends JpaRepository<NotificationSetting, UUID> {}
