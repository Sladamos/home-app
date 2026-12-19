package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualDownload;
import com.sladamos.organizer.domain.equipment.ManualFile;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.equipment.ManualOrigin;
import com.sladamos.organizer.domain.equipment.ManualStorage;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class OrganizerEquipmentManualService {

    private final EquipmentRepository equipmentRepository;
    private final ManualStorage manualStorage;
    private final ManualDownload manualDownload;

    public OrganizerEquipmentManualService(
            EquipmentRepository equipmentRepository, ManualStorage manualStorage, ManualDownload manualDownload) {
        this.equipmentRepository = equipmentRepository;
        this.manualStorage = manualStorage;
        this.manualDownload = manualDownload;
    }

    public ManualFile manual(EquipmentId equipmentId) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        Optional<ManualFile> manual = manualStorage.load(equipment);
        return manual.orElseThrow(() -> new OrganizerNotFoundException("organizer.manual.notFound"));
    }

    public void put(EquipmentId equipmentId, ManualFile file) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        equipment.requireOutsideTrash();
        manualStorage.store(equipment, file);
    }

    public void remove(EquipmentId equipmentId) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        equipment.requireOutsideTrash();
        manualStorage.remove(equipmentId);
    }

    public void download(EquipmentId equipmentId) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        equipment.requireOutsideTrash();
        ManualLink link = equipment
                .manualLink()
                .orElseThrow(() -> new OrganizerRuleViolationException("organizer.manual.withoutLink"));
        ManualContent content = manualDownload.download(link);
        ManualFile file = new ManualFile(link.fileName(), ManualOrigin.DOWNLOADED, content);
        manualStorage.store(equipment, file);
    }
}
