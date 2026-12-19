package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerEquipmentWarrantyService {

    private final EquipmentRepository equipmentRepository;
    private final WarrantyRepository warrantyRepository;

    public OrganizerEquipmentWarrantyService(
            EquipmentRepository equipmentRepository, WarrantyRepository warrantyRepository) {
        this.equipmentRepository = equipmentRepository;
        this.warrantyRepository = warrantyRepository;
    }

    public void pin(PinWarrantiesCommand command) {
        EquipmentId equipmentId = command.equipmentId();
        Equipment equipment = equipmentRepository.get(equipmentId);
        equipment.requireOutsideTrash();
        List<Warranty> warranties = warrantyRepository.active();
        warranties.stream()
                .filter(warranty -> command.warrantyIds().contains(warranty.id()))
                .filter(warranty -> !warranty.covers(equipmentId))
                .map(warranty -> warranty.covering(Optional.of(equipmentId)))
                .forEach(warrantyRepository::save);
        warranties.stream()
                .filter(warranty -> !command.warrantyIds().contains(warranty.id()))
                .filter(warranty -> warranty.covers(equipmentId))
                .map(warranty -> warranty.covering(Optional.empty()))
                .forEach(warrantyRepository::save);
    }
}
