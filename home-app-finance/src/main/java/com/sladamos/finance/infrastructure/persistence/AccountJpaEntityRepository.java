package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountJpaEntityRepository extends JpaRepository<AccountJpaEntity, UUID> {

    List<AccountJpaEntity> findAllByOrderByPlace();

    Optional<AccountJpaEntity> findFirstByOrderByPlaceDesc();
}
