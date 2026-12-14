package com.sladamos.scanner.connection

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ConnectionControllerTest {

    private val code = "homeapp-phone:1?url=https%3A%2F%2Fabc.supabase.co&key=k" +
        "&pairing=3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60&secret=s"
    private val connected = SavedConnection(PhoneConnection("https://abc.supabase.co", "k", "phone", "key"), null)
    private val connectionRelay = PlayedConnectionRelay()
    private val connectionStore = InMemoryConnectionStore(null)

    @Test
    fun waitsWithANumberAndConnectsAfterTheComputerConfirms() = runBlocking<Unit> {
        val connectionController = controller()

        connectionController.onCode(code)
        assertThat(connectionController.connectionState.savedConnection?.waitingNumber).isEqualTo("4821")
        connectionController.refresh()
        assertThat(connectionController.connectionState.savedConnection?.waitingNumber).isEqualTo("4821")
        connectionRelay.phoneStatus = PhoneStatus.CONNECTED
        connectionController.refresh()

        val savedConnection = connectionController.connectionState.savedConnection
        assertThat(savedConnection).isEqualTo(SavedConnection(connectionRelay.claims.single(), null))
        assertThat(connectionStore.savedConnection).isEqualTo(savedConnection)
    }

    @Test
    fun claimsACodeOnlyOnceWhileTheCameraStillSeesIt() {
        val connectionController = controller()

        connectionController.onCode(code)
        connectionController.onCode(code)

        assertThat(connectionRelay.claims).hasSize(1)
    }

    @Test
    fun tellsWhenTheComputerDidNotConfirm() = runBlocking<Unit> {
        val connectionController = controller()
        connectionController.onCode(code)
        connectionRelay.phoneStatus = PhoneStatus.DISCONNECTED

        connectionController.refresh()

        assertThat(connectionController.connectionState.savedConnection).isNull()
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.NOT_CONFIRMED)
        assertThat(connectionStore.savedConnection).isNull()
    }

    @Test
    fun tellsAnEndedCodeAnOldHomeAppAndMissingInternetApart() {
        val connectionController = controller()

        connectionRelay.claimAnswer = ClaimAnswer(ClaimStatus.CODE_ENDED, null)
        connectionController.onCode(code)
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.CODE_ENDED)
        connectionRelay.claimAnswer = ClaimAnswer(ClaimStatus.NO_CONNECTION, null)
        connectionController.onCode(code)
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.NO_INTERNET)
        connectionController.onCode("homeapp-scan:1?url=x")
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.OLD_HOME_APP)
        assertThat(connectionController.connectionState.savedConnection).isNull()
    }

    @Test
    fun staysConnectedWithoutInternet() = runBlocking<Unit> {
        connectionStore.savedConnection = connected
        connectionRelay.phoneStatus = PhoneStatus.UNKNOWN
        val connectionController = controller()

        connectionController.refresh()

        assertThat(connectionController.connectionState.savedConnection).isEqualTo(connected)
        assertThat(connectionController.connectionState.notice).isNull()
    }

    @Test
    fun forgetsTheConnectionThatTheComputerEnded() = runBlocking<Unit> {
        connectionStore.savedConnection = connected
        connectionRelay.phoneStatus = PhoneStatus.DISCONNECTED
        val connectionController = controller()

        connectionController.refresh()

        assertThat(connectionStore.savedConnection).isNull()
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.DISCONNECTED)
    }

    @Test
    fun disconnectsFromThePhoneWithoutAWarning() {
        connectionStore.savedConnection = connected
        val connectionController = controller()

        connectionController.disconnect()

        assertThat(connectionRelay.disconnected).containsExactly(connected.phoneConnection)
        assertThat(connectionStore.savedConnection).isNull()
        assertThat(connectionController.connectionState.notice).isNull()
    }

    private fun controller(): ConnectionController {
        val connectionTools = ConnectionTools(
            PhonePairingCodeReader(),
            connectionRelay,
            connectionStore,
            PhoneKeys(),
            Dispatchers.Unconfined,
        )
        return ConnectionController(connectionTools, CoroutineScope(Dispatchers.Unconfined))
    }
}
