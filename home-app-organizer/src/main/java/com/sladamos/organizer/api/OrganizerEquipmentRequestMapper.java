package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutEquipmentEntryRequest;
import com.sladamos.organizer.api.request.PutEquipmentRequest;
import com.sladamos.organizer.api.request.PutEquipmentWarrantiesRequest;
import com.sladamos.organizer.api.request.UploadedFile;
import com.sladamos.organizer.application.equipment.PinWarrantiesCommand;
import com.sladamos.organizer.application.equipment.PutEquipmentCommand;
import com.sladamos.organizer.domain.equipment.EntryText;
import com.sladamos.organizer.domain.equipment.EquipmentDescription;
import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentFacts;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentModel;
import com.sladamos.organizer.domain.equipment.EquipmentName;
import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualFile;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.equipment.ManualName;
import com.sladamos.organizer.domain.equipment.ManualOrigin;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class OrganizerEquipmentRequestMapper {

    public PutEquipmentCommand putEquipmentCommand(EquipmentId id, PutEquipmentRequest request) {
        EquipmentName name = new EquipmentName(request.name());
        EquipmentModel model = new EquipmentModel(request.model(), request.serialNumber());
        Optional<ManualLink> manualLink = Optional.ofNullable(request.manualLink())
                .filter(link -> !link.isBlank())
                .map(ManualLink::new);
        EquipmentDescription description = new EquipmentDescription(request.description());
        EquipmentFacts facts = new EquipmentFacts(description, Optional.ofNullable(request.boughtOn()), manualLink);
        return new PutEquipmentCommand(id, new EquipmentDetails(name, model, facts));
    }

    public EquipmentEntry entry(EquipmentId equipmentId, EquipmentEntryId id, PutEquipmentEntryRequest request) {
        EntryText text = new EntryText(request.text());
        return new EquipmentEntry(id, equipmentId, request.day(), text);
    }

    public PinWarrantiesCommand pinWarrantiesCommand(EquipmentId equipmentId, PutEquipmentWarrantiesRequest request) {
        if (request.warrantyIds() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.request");
        }
        Set<WarrantyId> warrantyIds =
                request.warrantyIds().stream().map(WarrantyId::new).collect(Collectors.toSet());
        return new PinWarrantiesCommand(equipmentId, warrantyIds);
    }

    public ManualFile manualFile(UploadedFile file) {
        ManualName name = new ManualName(file.name());
        ManualContent content = new ManualContent(file.content());
        return new ManualFile(name, ManualOrigin.ADDED, content);
    }
}
