package com.sladamos.organizer.domain.phone;

import java.util.List;

public interface PhoneTaskRepository {

    List<PhoneTask> waiting();

    void remove(PhoneTaskId id);
}
