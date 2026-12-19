package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyDetails;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class WarrantyViewMapper {

    public WarrantyView viewOf(Warranty warranty, List<WarrantyProof> proofs) {
        WarrantyDetails details = warranty.details();
        WarrantyReminderView reminder = warranty.term()
                .reminder()
                .map(lead -> reminderView(lead, warranty))
                .orElse(null);
        List<WarrantyProofView> proofViews =
                proofs.stream().map(this::proofView).toList();
        return new WarrantyView(
                warranty.id().value(),
                details.name().value(),
                details.purchase().shop(),
                details.description().value(),
                details.purchase().boughtOn().orElse(null),
                warranty.term().validUntil(),
                reminder,
                details.equipmentId().map(EquipmentId::value).orElse(null),
                proofViews);
    }

    public TrashedWarrantyView trashedViewOf(Warranty warranty) {
        LocalDate trashedOn = warranty.trashedOn().orElseThrow();
        LocalDate purgedOn = warranty.purgedOn().orElseThrow();
        return new TrashedWarrantyView(
                warranty.id().value(), warranty.details().name().value(), trashedOn, purgedOn);
    }

    private WarrantyReminderView reminderView(ReminderLead lead, Warranty warranty) {
        LocalDate day = lead.before(warranty.term().validUntil());
        return new WarrantyReminderView(lead.count(), lead.unit(), day);
    }

    private WarrantyProofView proofView(WarrantyProof proof) {
        return new WarrantyProofView(proof.id().value(), proof.name().value(), proof.kind());
    }
}
