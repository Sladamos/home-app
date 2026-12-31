package com.sladamos.trips.application.cost;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "TripsSettlementView",
        requiredProperties = {"totalGrosze", "plannedGrosze", "paid", "leadGrosze"})
public record SettlementView(
        long totalGrosze, long plannedGrosze, List<PaidView> paid, String leader, long leadGrosze) {}
