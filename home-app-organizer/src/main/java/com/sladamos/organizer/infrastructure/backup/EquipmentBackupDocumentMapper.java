package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.contents.EquipmentContents;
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
import com.sladamos.organizer.infrastructure.backup.EquipmentBackupDocument.EntryDocument;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class EquipmentBackupDocumentMapper {

    public List<EquipmentBackupDocument> documents(EquipmentContents contents) {
        Map<EquipmentId, List<EquipmentEntry>> entries =
                contents.entries().stream().collect(Collectors.groupingBy(EquipmentEntry::equipmentId));
        return contents.equipment().stream()
                .map(equipment -> document(equipment, entries.getOrDefault(equipment.id(), List.of())))
                .toList();
    }

    public EquipmentContents toContents(List<EquipmentBackupDocument> documents) {
        List<EquipmentBackupDocument> known = documents == null ? List.of() : documents;
        List<Equipment> equipment = known.stream().map(this::equipment).toList();
        List<EquipmentEntry> entries = known.stream().flatMap(this::entries).toList();
        return new EquipmentContents(equipment, entries);
    }

    private EquipmentBackupDocument document(Equipment equipment, List<EquipmentEntry> entriesFromNewest) {
        EquipmentDetails details = equipment.details();
        EquipmentFacts facts = details.facts();
        List<EntryDocument> entries = entriesFromNewest.reversed().stream()
                .map(entry -> new EntryDocument(
                        entry.id().value(), entry.day(), entry.text().value()))
                .toList();
        return new EquipmentBackupDocument(
                equipment.id().value(),
                details.name().value(),
                details.model().name(),
                details.model().serialNumber(),
                facts.description().value(),
                facts.boughtOn().orElse(null),
                facts.manualLink().map(ManualLink::value).orElse(null),
                equipment.photoId().map(EquipmentPhotoId::value).orElse(null),
                equipment.trashedOn().orElse(null),
                entries);
    }

    private Equipment equipment(EquipmentBackupDocument document) {
        EquipmentName name = new EquipmentName(document.name());
        EquipmentModel model = new EquipmentModel(document.model(), document.serialNumber());
        Optional<ManualLink> manualLink =
                Optional.ofNullable(document.manualLink()).map(ManualLink::new);
        EquipmentDescription description = new EquipmentDescription(document.description());
        EquipmentFacts facts = new EquipmentFacts(description, Optional.ofNullable(document.boughtOn()), manualLink);
        Optional<EquipmentPhotoId> photoId =
                Optional.ofNullable(document.photoId()).map(EquipmentPhotoId::new);
        EquipmentDetails details = new EquipmentDetails(name, model, facts);
        return new Equipment(
                new EquipmentId(document.id()), details, photoId, Optional.ofNullable(document.trashedOn()));
    }

    private Stream<EquipmentEntry> entries(EquipmentBackupDocument document) {
        EquipmentId equipmentId = new EquipmentId(document.id());
        return Optional.ofNullable(document.entries()).stream()
                .flatMap(List::stream)
                .map(entry -> new EquipmentEntry(
                        new EquipmentEntryId(entry.id()), equipmentId, entry.day(), new EntryText(entry.text())));
    }
}
