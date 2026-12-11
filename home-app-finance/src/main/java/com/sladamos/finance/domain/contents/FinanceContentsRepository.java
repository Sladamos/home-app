package com.sladamos.finance.domain.contents;

public interface FinanceContentsRepository {

    FinanceContents current();

    void replace(FinanceContents contents);
}
