package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentFacts;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.equipment.ManualName;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class EquipmentViewMapper {

    public EquipmentView viewOf(Equipment equipment, List<EquipmentEntry> entries, Optional<ManualName> manualName) {
        EquipmentDetails details = equipment.details();
        EquipmentFacts facts = details.facts();
        String link = facts.manualLink().map(ManualLink::value).orElse(null);
        String fileName = manualName.map(ManualName::value).orElse(null);
        List<EquipmentEntryView> entryViews =
                entries.stream().map(this::entryViewOf).toList();
        return new EquipmentView(
                equipment.id().value(),
                details.name().value(),
                details.model().name(),
                details.model().serialNumber(),
                facts.description().value(),
                facts.boughtOn().orElse(null),
                equipment.photoId().map(EquipmentPhotoId::value).orElse(null),
                new EquipmentManualView(link, fileName),
                entryViews);
    }

    public TrashedEquipmentView trashedViewOf(Equipment equipment) {
        LocalDate trashedOn = equipment.trashedOn().orElseThrow();
        LocalDate purgedOn = equipment.purgedOn().orElseThrow();
        return new TrashedEquipmentView(
                equipment.id().value(), equipment.details().name().value(), trashedOn, purgedOn);
    }

    private EquipmentEntryView entryViewOf(EquipmentEntry entry) {
        return new EquipmentEntryView(
                entry.id().value(), entry.day(), entry.text().value());
    }
}
