package com.sladamos.scanner.connection

import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ConnectionController(
    private val connectionTools: ConnectionTools,
    private val coroutineScope: CoroutineScope,
) {

    val connectionState = ConnectionState()

    init {
        connectionState.savedConnection = connectionTools.connectionStore.read()
    }

    fun onCode(rawValue: String) {
        if (connectionState.connecting || connectionState.savedConnection != null) {
            return
        }
        if (connectionTools.phonePairingCodeReader.isFromOlderHomeApp(rawValue)) {
            connectionState.notice = ConnectionNotice.OLD_HOME_APP
            return
        }
        val phonePairingCode = connectionTools.phonePairingCodeReader.read(rawValue) ?: return
        connectionState.connecting = true
        coroutineScope.launch { claim(phonePairingCode) }
    }

    suspend fun refresh() {
        val savedConnection = connectionState.savedConnection ?: return
        val phoneStatus = withContext(connectionTools.networkDispatcher) {
            connectionTools.connectionRelay.statusOf(savedConnection.phoneConnection)
        }
        if (connectionState.savedConnection != savedConnection) {
            return
        }
        if (phoneStatus == PhoneStatus.CONNECTED && savedConnection.waitingNumber != null) {
            keep(savedConnection.copy(waitingNumber = null))
        }
        if (phoneStatus == PhoneStatus.DISCONNECTED) {
            val waiting = savedConnection.waitingNumber != null
            forget(if (waiting) ConnectionNotice.NOT_CONFIRMED else ConnectionNotice.DISCONNECTED)
        }
    }

    fun disconnect() {
        val savedConnection = connectionState.savedConnection ?: return
        forget(null)
        coroutineScope.launch {
            withContext(connectionTools.networkDispatcher) {
                connectionTools.connectionRelay.disconnect(savedConnection.phoneConnection)
            }
        }
    }

    fun disconnectedByComputer() {
        forget(ConnectionNotice.DISCONNECTED)
    }

    private suspend fun claim(phonePairingCode: PhonePairingCode) {
        val phoneConnection = PhoneConnection(
            phonePairingCode.projectUrl,
            phonePairingCode.publishableKey,
            UUID.randomUUID().toString(),
            connectionTools.phoneKeys.newKey(),
        )
        val claimAnswer = withContext(connectionTools.networkDispatcher) {
            connectionTools.connectionRelay.claim(phonePairingCode, phoneConnection)
        }
        connectionState.connecting = false
        connectionState.notice = when (claimAnswer.status) {
            ClaimStatus.WAITING -> null
            ClaimStatus.CODE_ENDED -> ConnectionNotice.CODE_ENDED
            ClaimStatus.NO_CONNECTION -> ConnectionNotice.NO_INTERNET
        }
        if (claimAnswer.status == ClaimStatus.WAITING) {
            keep(SavedConnection(phoneConnection, claimAnswer.number))
        }
    }

    private fun keep(savedConnection: SavedConnection) {
        connectionTools.connectionStore.save(savedConnection)
        connectionState.savedConnection = savedConnection
    }

    private fun forget(notice: ConnectionNotice?) {
        connectionTools.connectionStore.forget()
        connectionState.savedConnection = null
        connectionState.notice = notice
    }
}
