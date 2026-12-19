package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerWarrantyService {

    private final WarrantyRepository warrantyRepository;
    private final WarrantyProofRepository warrantyProofRepository;
    private final EquipmentRepository equipmentRepository;
    private final WarrantyViewMapper warrantyViewMapper;

    public OrganizerWarrantyService(
            WarrantyRepository warrantyRepository,
            WarrantyProofRepository warrantyProofRepository,
            EquipmentRepository equipmentRepository,
            WarrantyViewMapper warrantyViewMapper) {
        this.warrantyRepository = warrantyRepository;
        this.warrantyProofRepository = warrantyProofRepository;
        this.equipmentRepository = equipmentRepository;
        this.warrantyViewMapper = warrantyViewMapper;
    }

    @Transactional(readOnly = true)
    public List<WarrantyView> all() {
        Map<WarrantyId, List<WarrantyProof>> proofs =
                warrantyProofRepository.all().stream().collect(Collectors.groupingBy(WarrantyProof::warrantyId));
        return warrantyRepository.active().stream()
                .map(warranty -> warrantyViewMapper.viewOf(warranty, proofs.getOrDefault(warranty.id(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public WarrantyView warranty(WarrantyId id) {
        Warranty warranty = warrantyRepository.get(id);
        List<WarrantyProof> proofs = warrantyProofRepository.ofWarranty(id);
        return warrantyViewMapper.viewOf(warranty, proofs);
    }

    public PutOutcome put(PutWarrantyCommand command) {
        command.details().equipmentId().ifPresent(equipmentRepository::get);
        Optional<Warranty> existing = warrantyRepository.findById(command.id());
        Warranty warranty = existing.map(known -> known.edited(command.details(), command.term()))
                .orElseGet(() -> new Warranty(command.id(), command.details(), command.term()));
        warrantyRepository.save(warranty);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }
}
