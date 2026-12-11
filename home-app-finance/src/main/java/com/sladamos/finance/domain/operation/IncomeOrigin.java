package com.sladamos.finance.domain.operation;

public record IncomeOrigin(IncomeSource source, IncomePurpose purpose) {

    public IncomeOrigin {
        source = source == null ? IncomeSource.OTHER : source;
        purpose = purpose == null ? IncomePurpose.UNKNOWN : purpose;
    }
}
