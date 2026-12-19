package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.equipment.EntryText;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentDescription;
import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentFacts;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentModel;
import com.sladamos.organizer.domain.equipment.EquipmentName;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.ManualLink;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class EquipmentPersistenceMapper {

    public Equipment toEquipment(EquipmentJpaEntity entity) {
        EquipmentId id = new EquipmentId(entity.getId());
        EquipmentName name = new EquipmentName(entity.getName());
        EquipmentModel model = new EquipmentModel(entity.getModel(), entity.getSerialNumber());
        Optional<ManualLink> manualLink =
                Optional.ofNullable(entity.getManualLink()).map(ManualLink::new);
        EquipmentDescription description = new EquipmentDescription(entity.getDescription());
        EquipmentFacts facts = new EquipmentFacts(description, Optional.ofNullable(entity.getBoughtOn()), manualLink);
        Optional<EquipmentPhotoId> photoId =
                Optional.ofNullable(entity.getPhotoId()).map(EquipmentPhotoId::new);
        EquipmentDetails details = new EquipmentDetails(name, model, facts);
        return new Equipment(id, details, photoId, Optional.ofNullable(entity.getTrashedOn()));
    }

    public void copy(Equipment equipment, EquipmentJpaEntity entity) {
        EquipmentDetails details = equipment.details();
        EquipmentFacts facts = details.facts();
        entity.setName(details.name().value());
        entity.setModel(details.model().name());
        entity.setSerialNumber(details.model().serialNumber());
        entity.setDescription(facts.description().value());
        entity.setBoughtOn(facts.boughtOn().orElse(null));
        entity.setManualLink(facts.manualLink().map(ManualLink::value).orElse(null));
        entity.setPhotoId(equipment.photoId().map(EquipmentPhotoId::value).orElse(null));
        entity.setTrashedOn(equipment.trashedOn().orElse(null));
    }

    public EquipmentEntry toEntry(EquipmentEntryJpaEntity entity) {
        return new EquipmentEntry(
                new EquipmentEntryId(entity.getId()),
                new EquipmentId(entity.getEquipmentId()),
                entity.getDay(),
                new EntryText(entity.getText()));
    }

    public void copy(EquipmentEntry entry, EquipmentEntryJpaEntity entity) {
        entity.setEquipmentId(entry.equipmentId().value());
        entity.setDay(entry.day());
        entity.setText(entry.text().value());
    }
}
