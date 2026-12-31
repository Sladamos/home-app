package com.sladamos.core.guest.api;

import com.sladamos.core.guest.application.ChangeGuestCommand;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.PutGuestCommand;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class GuestRequestMapper {

    public PutGuestCommand toPutCommand(UUID guestId, PutGuestRequest request) {
        List<String> modules = request.modules() == null ? List.of() : request.modules();
        return new PutGuestCommand(guestId, new GuestName(request.name()), Set.copyOf(modules));
    }

    public ChangeGuestCommand toChangeCommand(UUID guestId, PatchGuestRequest request) {
        Optional<GuestName> name = Optional.ofNullable(request.name()).map(GuestName::new);
        Optional<Set<String>> modules = Optional.ofNullable(request.modules()).map(Set::copyOf);
        Optional<Boolean> blocked = Optional.ofNullable(request.blocked());
        return new ChangeGuestCommand(guestId, name, modules, blocked);
    }
}
