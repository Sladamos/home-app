package com.sladamos.finance.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity(name = "FinanceLimitSetting")
@Table(schema = "finance", name = "limit_setting")
public class LimitSettingJpaEntity {

    public static final int ONLY_ID = 1;

    @Id
    private int id = ONLY_ID;

    @Column(name = "want_amount")
    private Long wantAmount;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            schema = "finance",
            name = "kind_limit",
            joinColumns = @JoinColumn(name = "setting_id", nullable = false))
    @MapKeyColumn(name = "kind_id", nullable = false)
    @Column(name = "amount", nullable = false)
    private Map<UUID, Long> kindAmounts = new HashMap<>();

    public Long getWantAmount() {
        return wantAmount;
    }

    public void setWantAmount(Long wantAmount) {
        this.wantAmount = wantAmount;
    }

    public Map<UUID, Long> getKindAmounts() {
        return kindAmounts;
    }

    public void setKindAmounts(Map<UUID, Long> kindAmounts) {
        this.kindAmounts = kindAmounts;
    }
}
