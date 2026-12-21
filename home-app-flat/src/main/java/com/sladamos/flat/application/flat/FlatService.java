package com.sladamos.flat.application.flat;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.application.PutOutcome;
import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatRepository;
import com.sladamos.flat.domain.flat.FlatState;
import com.sladamos.flat.domain.photo.FlatPhotoRepository;
import com.sladamos.flat.domain.plan.FlatPlanRepository;
import com.sladamos.flat.domain.rating.RatingRepository;
import com.sladamos.flat.domain.visit.VisitCheckRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatService {

    private final FlatRepository flatRepository;
    private final RatingRepository ratingRepository;
    private final VisitCheckRepository visitCheckRepository;
    private final FlatPhotoRepository flatPhotoRepository;
    private final FlatPlanRepository flatPlanRepository;
    private final FlatViewMapper flatViewMapper;

    public FlatService(
            FlatRepository flatRepository,
            RatingRepository ratingRepository,
            VisitCheckRepository visitCheckRepository,
            FlatPhotoRepository flatPhotoRepository,
            FlatPlanRepository flatPlanRepository,
            FlatViewMapper flatViewMapper) {
        this.flatRepository = flatRepository;
        this.ratingRepository = ratingRepository;
        this.visitCheckRepository = visitCheckRepository;
        this.flatPhotoRepository = flatPhotoRepository;
        this.flatPlanRepository = flatPlanRepository;
        this.flatViewMapper = flatViewMapper;
    }

    @FlatTransactional(readOnly = true)
    public List<FlatView> all() {
        List<Flat> flats = flatRepository.keptFromNewest();
        FlatAttachments attachments = new FlatAttachments(
                ratingRepository.all(),
                visitCheckRepository.all(),
                flatPhotoRepository.gallery(),
                flatPlanRepository.plannedFlats());
        return flats.stream()
                .map(flat -> flatViewMapper.viewOf(flat, attachments.of(flat.id())))
                .toList();
    }

    public PutOutcome put(PutFlatCommand command) {
        Optional<Flat> existing = flatRepository.findById(command.id());
        FlatState state = new FlatState(
                command.status(),
                command.visitAt(),
                existing.flatMap(flat -> flat.state().trashedOn()));
        Flat flat = new Flat(command.id(), command.details(), command.costs(), command.features(), state);
        flatRepository.save(flat);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeFlatCommand command) {
        Flat flat = flatRepository.get(command.id());
        Flat renoted = command.notes().map(flat::withNotes).orElse(flat);
        Flat changed = command.status().map(renoted::withStatus).orElse(renoted);
        flatRepository.save(changed);
    }
}
