package com.sladamos.organizer.application.phone;

import com.sladamos.organizer.domain.phone.PhoneTask;
import com.sladamos.organizer.domain.phone.PhoneTaskId;
import com.sladamos.organizer.domain.phone.PhoneTaskRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerPhoneTaskService {

    private final PhoneTaskRepository phoneTaskRepository;

    public OrganizerPhoneTaskService(PhoneTaskRepository phoneTaskRepository) {
        this.phoneTaskRepository = phoneTaskRepository;
    }

    @Transactional(readOnly = true)
    public List<PhoneTaskView> waiting() {
        return phoneTaskRepository.waiting().stream().map(this::viewOf).toList();
    }

    public void remove(PhoneTaskId id) {
        phoneTaskRepository.remove(id);
    }

    private PhoneTaskView viewOf(PhoneTask phoneTask) {
        return new PhoneTaskView(
                phoneTask.id().value(), phoneTask.text(), phoneTask.description(), phoneTask.writtenAt());
    }
}
