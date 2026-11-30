package com.sladamos.activity.pool.model.entity;

import com.sladamos.activity.model.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
@ToString(callSuper = true)
@Table(name = "POOL")
public class PoolEntity extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @PositiveOrZero(message = "activity.validation.defaultLength")
    private Integer defaultLength;

    private String location;
}
