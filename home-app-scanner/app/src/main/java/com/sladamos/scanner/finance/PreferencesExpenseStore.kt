package com.sladamos.scanner.finance

import android.content.Context

class PreferencesExpenseStore(
    context: Context,
    private val writtenExpensesText: WrittenExpensesText,
) : ExpenseStore {

    private val preferences = context.applicationContext.getSharedPreferences("finance", Context.MODE_PRIVATE)
    private val expensesKey = "expenses"
    private val draftKey = "draft"

    override fun read(): List<WrittenExpense> {
        return writtenExpensesText.read(preferences.getString(expensesKey, null).orEmpty())
    }

    override fun change(newContent: (List<WrittenExpense>) -> List<WrittenExpense>) {
        synchronized(preferences) {
            val changed = newContent(read())
            preferences.edit().putString(expensesKey, writtenExpensesText.textOf(changed)).apply()
        }
    }

    override fun readDraft(): String = preferences.getString(draftKey, null).orEmpty()

    override fun saveDraft(text: String) {
        preferences.edit().putString(draftKey, text).apply()
    }
}
