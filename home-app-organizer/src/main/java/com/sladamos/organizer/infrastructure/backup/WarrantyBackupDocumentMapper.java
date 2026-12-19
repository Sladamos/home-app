package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.contents.WarrantyContents;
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
import com.sladamos.organizer.infrastructure.backup.WarrantyBackupDocument.ProofDocument;
import com.sladamos.organizer.infrastructure.backup.WarrantyBackupDocument.ReminderDocument;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class WarrantyBackupDocumentMapper {

    public List<WarrantyBackupDocument> warrantyDocuments(WarrantyContents contents) {
        Map<WarrantyId, List<WarrantyProof>> proofs =
                contents.proofs().stream().collect(Collectors.groupingBy(WarrantyProof::warrantyId));
        return contents.warranties().stream()
                .map(warranty -> warrantyDocument(warranty, proofs.getOrDefault(warranty.id(), List.of())))
                .toList();
    }

    public WarrantyContents toContents(List<WarrantyBackupDocument> documents) {
        List<WarrantyBackupDocument> known = documents == null ? List.of() : documents;
        List<Warranty> warranties = known.stream().map(this::warranty).toList();
        List<WarrantyProof> proofs = known.stream().flatMap(this::proofs).toList();
        return new WarrantyContents(warranties, proofs);
    }

    private WarrantyBackupDocument warrantyDocument(Warranty warranty, List<WarrantyProof> proofs) {
        WarrantyDetails details = warranty.details();
        ReminderDocument reminder = warranty.term()
                .reminder()
                .map(lead -> new ReminderDocument(lead.count(), lead.unit()))
                .orElse(null);
        List<ProofDocument> proofDocuments = proofs.stream()
                .map(proof -> new ProofDocument(proof.id().value(), proof.name().value(), proof.kind()))
                .toList();
        return new WarrantyBackupDocument(
                warranty.id().value(),
                details.name().value(),
                details.purchase().shop(),
                details.description().value(),
                details.purchase().boughtOn().orElse(null),
                warranty.term().validUntil(),
                reminder,
                warranty.trashedOn().orElse(null),
                details.equipmentId().map(EquipmentId::value).orElse(null),
                proofDocuments);
    }

    private Warranty warranty(WarrantyBackupDocument document) {
        WarrantyPurchase purchase = new WarrantyPurchase(document.shop(), Optional.ofNullable(document.boughtOn()));
        Optional<EquipmentId> equipmentId =
                Optional.ofNullable(document.equipmentId()).map(EquipmentId::new);
        WarrantyDescription description = new WarrantyDescription(document.description());
        WarrantyDetails details =
                new WarrantyDetails(new WarrantyName(document.name()), purchase, description, equipmentId);
        Optional<ReminderLead> reminder = Optional.ofNullable(document.reminder())
                .map(known -> new ReminderLead(known.beforeCount(), known.beforeUnit()));
        WarrantyTerm term = new WarrantyTerm(document.validUntil(), reminder);
        return new Warranty(new WarrantyId(document.id()), details, term, Optional.ofNullable(document.trashedOn()));
    }

    private Stream<WarrantyProof> proofs(WarrantyBackupDocument document) {
        WarrantyId warrantyId = new WarrantyId(document.id());
        return Optional.ofNullable(document.proofs()).stream()
                .flatMap(List::stream)
                .map(proof -> new WarrantyProof(
                        new ProofId(proof.id()), warrantyId, new ProofName(proof.name()), proof.kind()));
    }
}
