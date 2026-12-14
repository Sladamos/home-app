package com.sladamos.scanner.finance

interface ExpenseStore {

    fun read(): List<WrittenExpense>

    fun change(newContent: (List<WrittenExpense>) -> List<WrittenExpense>)

    fun readDraft(): String

    fun saveDraft(text: String)
}
