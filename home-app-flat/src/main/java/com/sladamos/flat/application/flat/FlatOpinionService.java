package com.sladamos.flat.application.flat;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.application.sharing.FlatConnection;
import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatRepository;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.rating.Rating;
import com.sladamos.flat.domain.rating.RatingRepository;
import com.sladamos.flat.domain.visit.VisitCheck;
import com.sladamos.flat.domain.visit.VisitCheckId;
import com.sladamos.flat.domain.visit.VisitCheckRepository;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatOpinionService {

    private final FlatRepository flatRepository;
    private final RatingRepository ratingRepository;
    private final VisitCheckRepository visitCheckRepository;
    private final FlatConnection flatConnection;

    public FlatOpinionService(
            FlatRepository flatRepository,
            RatingRepository ratingRepository,
            VisitCheckRepository visitCheckRepository,
            FlatConnection flatConnection) {
        this.flatRepository = flatRepository;
        this.ratingRepository = ratingRepository;
        this.visitCheckRepository = visitCheckRepository;
        this.flatConnection = flatConnection;
    }

    public void rate(RateFlatCommand command) {
        Flat flat = flatRepository.get(command.flatId());
        Person me = flatConnection.currentPerson();
        ratingRepository.save(new Rating(flat.id(), me, command.stars()));
    }

    public void answer(VisitCheck check) {
        flatRepository.get(check.id().flatId());
        visitCheckRepository.save(check);
    }

    public void forgetAnswer(VisitCheckId id) {
        visitCheckRepository.remove(id);
    }
}
