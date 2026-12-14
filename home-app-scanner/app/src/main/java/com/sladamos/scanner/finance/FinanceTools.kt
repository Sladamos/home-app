package com.sladamos.scanner.finance

import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher

class FinanceTools(
    val expenseStore: ExpenseStore,
    val expenseRelay: ExpenseRelay,
    val expenseSendingSchedule: ExpenseSendingSchedule,
    val today: () -> LocalDate,
    val networkDispatcher: CoroutineDispatcher,
)
