package com.sladamos.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class UpdateState {
    var offer by mutableStateOf<PhoneRelease?>(null)
    var downloadPercent by mutableStateOf<Int?>(null)
    var failed by mutableStateOf(false)
}
