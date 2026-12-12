package com.sladamos.finance.domain.account;

public record Account(AccountId id, AccountDetails details, boolean archived) {

    public boolean isCash() {
        return details.type() == AccountType.CASH;
    }

    public boolean isEveryday() {
        return isCash() || details.type() == AccountType.CURRENT;
    }

    public boolean isOpenDeposit() {
        return details.type() == AccountType.DEPOSIT && !archived;
    }

    public Account withDetails(AccountDetails newDetails) {
        return new Account(id, newDetails, archived);
    }

    public Account withArchived(boolean nowArchived) {
        return new Account(id, details, nowArchived);
    }
}
