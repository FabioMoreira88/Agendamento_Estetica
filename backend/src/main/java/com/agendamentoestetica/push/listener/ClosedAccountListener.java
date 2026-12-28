package com.agendamentoestetica.push.listener;

import com.agendamentoestetica.identity.AccountClosing;
import com.agendamentoestetica.push.service.OwnDeviceService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ClosedAccountListener {

    private final OwnDeviceService devices;

    public ClosedAccountListener(OwnDeviceService devices) {
        this.devices = devices;
    }

    @EventListener
    public void on(AccountClosing closing) {
        devices.forget(closing.userId());
    }
}
