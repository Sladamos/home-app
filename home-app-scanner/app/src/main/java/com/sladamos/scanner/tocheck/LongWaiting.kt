package com.sladamos.scanner.tocheck

data class LongWaiting(val phoneExpenses: Int, val recurringMonths: Int, val books: Int) {

    fun isEmpty(): Boolean = phoneExpenses == 0 && recurringMonths == 0 && books == 0
}
