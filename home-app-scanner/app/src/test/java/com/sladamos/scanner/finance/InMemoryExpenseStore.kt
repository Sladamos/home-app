package com.sladamos.scanner.finance

class InMemoryExpenseStore : ExpenseStore {

    var expenses = emptyList<WrittenExpense>()
    var draft = ""

    override fun read(): List<WrittenExpense> = expenses

    override fun change(newContent: (List<WrittenExpense>) -> List<WrittenExpense>) {
        expenses = newContent(expenses)
    }

    override fun readDraft(): String = draft

    override fun saveDraft(text: String) {
        draft = text
    }
}
