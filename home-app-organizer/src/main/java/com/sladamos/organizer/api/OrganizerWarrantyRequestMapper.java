package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutWarrantyRequest;
import com.sladamos.organizer.api.request.UploadedFile;
import com.sladamos.organizer.api.request.WarrantyReminderRequest;
import com.sladamos.organizer.application.warranty.AddProofCommand;
import com.sladamos.organizer.application.warranty.PutWarrantyCommand;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.ProofName;
import com.sladamos.organizer.domain.warranty.WarrantyDescription;
import com.sladamos.organizer.domain.warranty.WarrantyDetails;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyName;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyPurchase;
import com.sladamos.organizer.domain.warranty.WarrantyTerm;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerWarrantyRequestMapper {

    public PutWarrantyCommand putWarrantyCommand(WarrantyId id, PutWarrantyRequest request) {
        WarrantyName name = new WarrantyName(request.name());
        WarrantyPurchase purchase = new WarrantyPurchase(request.shop(), Optional.ofNullable(request.boughtOn()));
        WarrantyDescription description = new WarrantyDescription(request.description());
        Optional<EquipmentId> equipmentId =
                Optional.ofNullable(request.equipmentId()).map(EquipmentId::new);
        WarrantyDetails details = new WarrantyDetails(name, purchase, description, equipmentId);
        Optional<ReminderLead> reminder =
                Optional.ofNullable(request.reminder()).map(this::reminderLead);
        WarrantyTerm term = new WarrantyTerm(request.validUntil(), reminder);
        return new PutWarrantyCommand(id, details, term);
    }

    public AddProofCommand addProofCommand(WarrantyId warrantyId, ProofId proofId, UploadedFile file) {
        ProofContent content = new ProofContent(file.content());
        ProofName name = new ProofName(file.name());
        WarrantyProof proof = new WarrantyProof(proofId, warrantyId, name, content.kind());
        return new AddProofCommand(proof, content);
    }

    private ReminderLead reminderLead(WarrantyReminderRequest request) {
        if (request.beforeCount() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
        return new ReminderLead(request.beforeCount(), request.beforeUnit());
    }
}
