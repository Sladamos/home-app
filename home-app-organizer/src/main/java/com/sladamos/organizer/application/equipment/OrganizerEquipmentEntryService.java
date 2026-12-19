package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentEntryRepository;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerEquipmentEntryService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentEntryRepository equipmentEntryRepository;

    public OrganizerEquipmentEntryService(
            EquipmentRepository equipmentRepository, EquipmentEntryRepository equipmentEntryRepository) {
        this.equipmentRepository = equipmentRepository;
        this.equipmentEntryRepository = equipmentEntryRepository;
    }

    public PutOutcome put(EquipmentEntry entry) {
        Equipment equipment = equipmentRepository.get(entry.equipmentId());
        equipment.requireOutsideTrash();
        Optional<EquipmentEntry> existing = equipmentEntryRepository.findById(entry.id());
        existing.ifPresent(known -> requireOwner(known, entry.equipmentId()));
        equipmentEntryRepository.save(entry);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void remove(EquipmentId equipmentId, EquipmentEntryId id) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        equipment.requireOutsideTrash();
        Optional<EquipmentEntry> existing = equipmentEntryRepository.findById(id);
        if (existing.isEmpty()) {
            return;
        }
        requireOwner(existing.get(), equipmentId);
        equipmentEntryRepository.remove(id);
    }

    private void requireOwner(EquipmentEntry entry, EquipmentId equipmentId) {
        if (!entry.belongsTo(equipmentId)) {
            throw new OrganizerRuleViolationException("organizer.entry.otherEquipment");
        }
    }
}
