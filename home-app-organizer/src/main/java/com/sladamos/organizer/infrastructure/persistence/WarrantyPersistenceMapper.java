package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.ProofName;
import com.sladamos.organizer.domain.warranty.Warranty;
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
public class WarrantyPersistenceMapper {

    public Warranty toWarranty(WarrantyJpaEntity entity) {
        WarrantyId id = new WarrantyId(entity.getId());
        WarrantyPurchase purchase = new WarrantyPurchase(entity.getShop(), Optional.ofNullable(entity.getBoughtOn()));
        Optional<EquipmentId> equipmentId =
                Optional.ofNullable(entity.getEquipmentId()).map(EquipmentId::new);
        WarrantyDescription description = new WarrantyDescription(entity.getDescription());
        WarrantyDetails details =
                new WarrantyDetails(new WarrantyName(entity.getName()), purchase, description, equipmentId);
        Optional<ReminderLead> reminder = Optional.ofNullable(entity.getRemindBeforeCount())
                .map(count -> new ReminderLead(count, entity.getRemindBeforeUnit()));
        WarrantyTerm term = new WarrantyTerm(entity.getValidUntil(), reminder);
        return new Warranty(id, details, term, Optional.ofNullable(entity.getTrashedOn()));
    }

    public void copy(Warranty warranty, WarrantyJpaEntity entity) {
        WarrantyDetails details = warranty.details();
        entity.setName(details.name().value());
        entity.setShop(details.purchase().shop());
        entity.setDescription(details.description().value());
        entity.setBoughtOn(details.purchase().boughtOn().orElse(null));
        entity.setValidUntil(warranty.term().validUntil());
        Optional<ReminderLead> reminder = warranty.term().reminder();
        entity.setRemindBeforeCount(reminder.map(ReminderLead::count).orElse(null));
        entity.setRemindBeforeUnit(reminder.map(ReminderLead::unit).orElse(null));
        entity.setEquipmentId(details.equipmentId().map(EquipmentId::value).orElse(null));
        entity.setTrashedOn(warranty.trashedOn().orElse(null));
    }

    public WarrantyProof toProof(WarrantyProofJpaEntity entity) {
        return new WarrantyProof(
                new ProofId(entity.getId()),
                new WarrantyId(entity.getWarrantyId()),
                new ProofName(entity.getFileName()),
                entity.getKind());
    }

    public void copy(WarrantyProof proof, WarrantyProofJpaEntity entity) {
        entity.setWarrantyId(proof.warrantyId().value());
        entity.setFileName(proof.name().value());
        entity.setKind(proof.kind());
    }
}
