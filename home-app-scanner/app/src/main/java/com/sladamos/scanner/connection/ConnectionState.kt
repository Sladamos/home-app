package com.sladamos.scanner.connection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ConnectionState {

    var savedConnection by mutableStateOf<SavedConnection?>(null)

    var notice by mutableStateOf<ConnectionNotice?>(null)

    var connecting by mutableStateOf(false)
}
