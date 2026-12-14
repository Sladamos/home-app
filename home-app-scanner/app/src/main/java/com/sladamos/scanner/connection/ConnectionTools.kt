package com.sladamos.scanner.connection

import kotlinx.coroutines.CoroutineDispatcher

class ConnectionTools(
    val phonePairingCodeReader: PhonePairingCodeReader,
    val connectionRelay: ConnectionRelay,
    val connectionStore: ConnectionStore,
    val phoneKeys: PhoneKeys,
    val networkDispatcher: CoroutineDispatcher,
)
