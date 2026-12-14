package com.sladamos.scanner.finance

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class FinanceState {

    var text by mutableStateOf("")

    var expenses by mutableStateOf(emptyList<WrittenExpense>())

    var sending by mutableStateOf(false)

    var notice by mutableStateOf<FinanceNotice?>(null)
}
