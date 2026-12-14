package com.sladamos.scanner.connection

import com.sladamos.scanner.R

enum class ConnectionNotice(val text: Int) {
    CODE_ENDED(R.string.connection_code_ended),
    NOT_CONFIRMED(R.string.connection_not_confirmed),
    DISCONNECTED(R.string.connection_disconnected),
    NO_INTERNET(R.string.connection_no_internet),
    OLD_HOME_APP(R.string.connection_old_home_app),
}
