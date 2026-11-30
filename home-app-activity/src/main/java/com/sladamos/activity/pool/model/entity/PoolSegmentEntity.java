package com.sladamos.activity.pool.model.entity;

import com.sladamos.activity.model.entity.ActivityEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@Table(name = "POOL_SEGMENT")
public class PoolSegmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    private ActivityEntity activity;

    @ManyToOne(fetch = FetchType.LAZY)
    private PoolEntity pool;

    @PositiveOrZero(message = "activity.validation.numberOfPools")
    private Integer numberOfPools;

    @PositiveOrZero(message = "activity.validation.poolLength")
    private Integer poolLength;

    @Enumerated(EnumType.STRING)
    private SwimmingStyle swimmingStyle;
}
