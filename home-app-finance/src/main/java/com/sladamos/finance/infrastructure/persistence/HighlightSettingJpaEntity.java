package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.HighlightMode;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity(name = "FinanceHighlightSetting")
@Table(schema = "finance", name = "highlight_setting")
public class HighlightSettingJpaEntity {

    public static final int ONLY_ID = 1;

    @Id
    private int id = ONLY_ID;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 10)
    private HighlightMode mode = HighlightMode.BIGGEST;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            schema = "finance",
            name = "highlighted_kind",
            joinColumns = @JoinColumn(name = "setting_id", nullable = false))
    @Column(name = "kind_id", nullable = false)
    private Set<UUID> kindIds = new HashSet<>();

    public HighlightMode getMode() {
        return mode;
    }

    public void setMode(HighlightMode mode) {
        this.mode = mode;
    }

    public Set<UUID> getKindIds() {
        return kindIds;
    }

    public void setKindIds(Set<UUID> kindIds) {
        this.kindIds = kindIds;
    }
}
