package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.phone.PhoneTask;
import com.sladamos.organizer.domain.phone.PhoneTaskId;
import com.sladamos.organizer.domain.phone.PhoneTaskRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPhoneTaskRepository implements PhoneTaskRepository {

    private final PhoneTaskJpaEntityRepository phoneTaskJpaEntityRepository;

    public JpaPhoneTaskRepository(PhoneTaskJpaEntityRepository phoneTaskJpaEntityRepository) {
        this.phoneTaskJpaEntityRepository = phoneTaskJpaEntityRepository;
    }

    @Override
    public List<PhoneTask> waiting() {
        return phoneTaskJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::phoneTaskOf)
                .toList();
    }

    @Override
    public void remove(PhoneTaskId id) {
        phoneTaskJpaEntityRepository.deleteById(id.value());
    }

    private PhoneTask phoneTaskOf(PhoneTaskJpaEntity entity) {
        PhoneTaskId id = new PhoneTaskId(entity.getId());
        return new PhoneTask(id, entity.getWrittenText(), entity.getDescription(), entity.getWrittenAt());
    }
}
