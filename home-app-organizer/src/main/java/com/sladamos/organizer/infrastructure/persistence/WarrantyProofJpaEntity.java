package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.warranty.ProofKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity(name = "OrganizerWarrantyProof")
@Table(schema = "organizer", name = "warranty_proof")
public class WarrantyProofJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "warranty_id")
    private UUID warrantyId;

    @Column(name = "file_name")
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind")
    private ProofKind kind;

    protected WarrantyProofJpaEntity() {}

    public WarrantyProofJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWarrantyId() {
        return warrantyId;
    }

    public void setWarrantyId(UUID warrantyId) {
        this.warrantyId = warrantyId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public ProofKind getKind() {
        return kind;
    }

    public void setKind(ProofKind kind) {
        this.kind = kind;
    }
}
