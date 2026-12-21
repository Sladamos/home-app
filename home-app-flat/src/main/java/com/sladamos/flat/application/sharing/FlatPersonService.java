package com.sladamos.flat.application.sharing;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.person.NamedPerson;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.person.PersonName;
import com.sladamos.flat.domain.person.PersonRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatPersonService {

    private final PersonRepository personRepository;
    private final FlatConnection flatConnection;

    public FlatPersonService(PersonRepository personRepository, FlatConnection flatConnection) {
        this.personRepository = personRepository;
        this.flatConnection = flatConnection;
    }

    @FlatTransactional(readOnly = true)
    public List<NamedPerson> all() {
        return personRepository.all();
    }

    public void introduceMe(PersonName name) {
        Person me = flatConnection.currentPerson();
        personRepository.save(new NamedPerson(me, name));
    }
}
