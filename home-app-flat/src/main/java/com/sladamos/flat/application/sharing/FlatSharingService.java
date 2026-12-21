package com.sladamos.flat.application.sharing;

import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.person.NamedPerson;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.person.PersonName;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;

@Service
public class FlatSharingService {

    private final FlatConnection flatConnection;
    private final FlatPersonService flatPersonService;
    private final GuestLogins guestLogins;
    private final InvitationCodes invitationCodes;
    private final SharedAddressStore sharedAddressStore;

    public FlatSharingService(
            FlatConnection flatConnection,
            FlatPersonService flatPersonService,
            GuestLogins guestLogins,
            InvitationCodes invitationCodes,
            SharedAddressStore sharedAddressStore) {
        this.flatConnection = flatConnection;
        this.flatPersonService = flatPersonService;
        this.guestLogins = guestLogins;
        this.invitationCodes = invitationCodes;
        this.sharedAddressStore = sharedAddressStore;
    }

    public FlatSharingView current() {
        SharedConnectionState state = flatConnection.state();
        Person me = flatConnection.currentPerson();
        List<NamedPerson> people = isReadable(state) ? flatPersonService.all() : List.of();
        return new FlatSharingView(
                state,
                guestLogins.isAvailable(),
                guestLogins.isInvited(),
                nameOf(people, person -> person == me),
                nameOf(people, person -> person != me));
    }

    public FlatInvitationView invite(PersonName name) {
        requireOwnFlats();
        SharedDatabaseAddress address = guestLogins.invite();
        flatPersonService.introduceMe(name);
        String code = invitationCodes.write(address);
        return new FlatInvitationView(code);
    }

    public FlatSharingView takeInvitationBack() {
        guestLogins.takeBack();
        return current();
    }

    public FlatSharingView connect(ConnectCommand command) {
        SharedDatabaseAddress address = invitationCodes.read(command.code());
        flatConnection.connect(address);
        sharedAddressStore.save(address);
        flatPersonService.introduceMe(command.name());
        return current();
    }

    public FlatSharingView disconnect() {
        sharedAddressStore.forget();
        flatConnection.disconnect();
        return current();
    }

    private void requireOwnFlats() {
        if (flatConnection.currentPerson() == Person.GUEST) {
            throw new FlatRuleViolationException("flat.sharing.connected");
        }
    }

    private boolean isReadable(SharedConnectionState state) {
        return state == SharedConnectionState.OWN || state == SharedConnectionState.CONNECTED;
    }

    private String nameOf(List<NamedPerson> people, Predicate<Person> isWanted) {
        return people.stream()
                .filter(named -> isWanted.test(named.person()))
                .map(named -> named.name().value())
                .findFirst()
                .orElse(null);
    }
}
