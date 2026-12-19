package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryRepository;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.equipment.ManualName;
import com.sladamos.organizer.domain.equipment.ManualStorage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerEquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentEntryRepository equipmentEntryRepository;
    private final ManualStorage manualStorage;
    private final EquipmentViewMapper equipmentViewMapper;

    public OrganizerEquipmentService(
            EquipmentRepository equipmentRepository,
            EquipmentEntryRepository equipmentEntryRepository,
            ManualStorage manualStorage,
            EquipmentViewMapper equipmentViewMapper) {
        this.equipmentRepository = equipmentRepository;
        this.equipmentEntryRepository = equipmentEntryRepository;
        this.manualStorage = manualStorage;
        this.equipmentViewMapper = equipmentViewMapper;
    }

    @Transactional(readOnly = true)
    public List<EquipmentView> all() {
        Map<EquipmentId, List<EquipmentEntry>> entries = equipmentEntryRepository.allFromNewest().stream()
                .collect(Collectors.groupingBy(EquipmentEntry::equipmentId));
        return equipmentRepository.active().stream()
                .map(equipment -> viewOf(equipment, entries.getOrDefault(equipment.id(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentView equipment(EquipmentId id) {
        Equipment equipment = equipmentRepository.get(id);
        List<EquipmentEntry> entries = equipmentEntryRepository.ofEquipmentFromNewest(id);
        return viewOf(equipment, entries);
    }

    public PutOutcome put(PutEquipmentCommand command) {
        Optional<Equipment> existing = equipmentRepository.findById(command.id());
        Equipment equipment = existing.map(known -> known.edited(command.details()))
                .orElseGet(() -> new Equipment(command.id(), command.details()));
        equipmentRepository.save(equipment);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    private EquipmentView viewOf(Equipment equipment, List<EquipmentEntry> entries) {
        Optional<ManualName> manualName = manualStorage.nameOf(equipment);
        EquipmentCard card = new EquipmentCard(equipment, entries, manualName);
        return equipmentViewMapper.viewOf(card);
    }
}
