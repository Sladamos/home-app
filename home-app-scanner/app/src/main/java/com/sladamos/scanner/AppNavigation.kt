package com.sladamos.scanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AppNavigation {

    var page by mutableStateOf(AppPage.START)
        private set

    fun open(appPage: AppPage) {
        page = appPage
    }
}
