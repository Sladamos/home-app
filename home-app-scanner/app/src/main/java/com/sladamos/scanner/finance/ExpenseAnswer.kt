package com.sladamos.scanner.finance

enum class ExpenseAnswer(val reply: String) {
    ADDED("added"),
    WRONG_EXPENSE("wrong_expense"),
    TOO_MANY("too_many"),
    DISCONNECTED("disconnected"),
    OLD_FINANCE(""),
    NOT_DELIVERED(""),
}
