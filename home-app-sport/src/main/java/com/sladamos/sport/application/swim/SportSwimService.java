package com.sladamos.sport.application.swim;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimRepository;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportSwimService {

    private final SwimRepository swimRepository;
    private final SwimViewMapper swimViewMapper;

    public SportSwimService(SwimRepository swimRepository, SwimViewMapper swimViewMapper) {
        this.swimRepository = swimRepository;
        this.swimViewMapper = swimViewMapper;
    }

    @Transactional(readOnly = true)
    public List<SwimView> all() {
        return swimRepository.active().stream().map(swimViewMapper::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public SwimView swim(SwimId id) {
        Swim swim = swimRepository.get(id);
        return swimViewMapper.viewOf(swim);
    }

    public PutOutcome put(PutSwimCommand command) {
        Optional<Swim> existing = swimRepository.findById(command.id());
        Swim swim = existing.map(known -> known.changed(command.details()))
                .orElseGet(() -> new Swim(command.id(), command.details(), new TrashMark(Optional.empty())));
        swimRepository.save(swim);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeSwimCommand command) {
        Swim swim = swimRepository.get(command.id());
        SwimDetails details = command.changes().appliedTo(swim.details());
        Swim changed = swim.changed(details);
        swimRepository.save(changed);
    }
}
