package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.SharedAddressStore;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

@Component
public class SharedConnectionStarter implements InitializingBean {

    private final FlatDatabase flatDatabase;
    private final SharedAddressStore sharedAddressStore;

    public SharedConnectionStarter(FlatDatabase flatDatabase, SharedAddressStore sharedAddressStore) {
        this.flatDatabase = flatDatabase;
        this.sharedAddressStore = sharedAddressStore;
    }

    @Override
    public void afterPropertiesSet() {
        sharedAddressStore.saved().ifPresent(flatDatabase::use);
    }
}
