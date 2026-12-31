package com.sladamos.trips.application.cost;

import java.util.List;

public record SettlementView(
        long totalGrosze, long plannedGrosze, List<PaidView> paid, String leader, long leadGrosze) {}
