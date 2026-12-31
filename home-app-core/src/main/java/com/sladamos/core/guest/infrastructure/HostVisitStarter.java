package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.HostCodeStore;
import org.springframework.beans.factory.InitializingBean;

public class HostVisitStarter implements InitializingBean {

    private final HostCodeStore hostCodeStore;
    private final GuestHostLink guestHostLink;

    public HostVisitStarter(HostCodeStore hostCodeStore, GuestHostLink guestHostLink) {
        this.hostCodeStore = hostCodeStore;
        this.guestHostLink = guestHostLink;
    }

    @Override
    public void afterPropertiesSet() {
        hostCodeStore.saved().ifPresent(guestHostLink::use);
    }
}
