package com.sladamos.trips.application.person;

import com.sladamos.core.GuestDirectory;
import com.sladamos.core.SharedGuest;
import com.sladamos.trips.TripsModule;
import com.sladamos.trips.application.TripsConnection;
import com.sladamos.trips.application.TripsSeat;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.domain.person.Person;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.person.PersonRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class TripsPeopleService {

    private final PersonRepository personRepository;
    private final GuestDirectory guestDirectory;
    private final TripsConnection tripsConnection;

    public TripsPeopleService(
            PersonRepository personRepository, GuestDirectory guestDirectory, TripsConnection tripsConnection) {
        this.personRepository = personRepository;
        this.guestDirectory = guestDirectory;
        this.tripsConnection = tripsConnection;
    }

    public SeatView seat() {
        TripsSeat seat = tripsConnection.seat();
        return new SeatView(seat.side(), seat.me().value(), seat.hostName().orElse(null));
    }

    public List<PersonView> people() {
        TripsSeat seat = tripsConnection.seat();
        if (!seat.isGuest()) {
            refresh();
        }
        List<Person> people = personRepository.all();
        return people.stream().map(person -> viewOf(person, seat)).toList();
    }

    /** Only this computer's own trips learn their people; a guest reads them from the visited database. */
    public void refresh() {
        TripsSeat seat = tripsConnection.seat();
        if (seat.isGuest()) {
            return;
        }
        String ownerName = guestDirectory.hostName().orElse("");
        List<Person> people = new ArrayList<>();
        people.add(new Person(PersonId.OWNER, ownerName, true));
        List<SharedGuest> guests = guestDirectory.guestsOf(TripsModule.ID);
        guests.forEach(guest -> people.add(new Person(new PersonId(guest.login()), guest.name(), true)));
        List<Person> current = personRepository.all();
        List<Person> stillActive = current.stream().filter(Person::active).toList();
        boolean unchanged = stillActive.size() == people.size() && stillActive.containsAll(people);
        if (!unchanged) {
            personRepository.keepOnly(people);
        }
    }

    private PersonView viewOf(Person person, TripsSeat seat) {
        boolean owner = person.id().equals(PersonId.OWNER);
        String name = owner && person.name().isEmpty() ? seat.hostName().orElse("") : person.name();
        boolean me = person.id().equals(seat.me());
        return new PersonView(person.id().value(), name, owner, me, person.active());
    }
}
