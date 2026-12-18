package com.sladamos.scanner

import com.sladamos.scanner.finance.FinanceScreen
import com.sladamos.scanner.organizer.OrganizerScreen

class AppScreens(
    val appNavigation: AppNavigation,
    val connectScreen: ConnectScreen,
    val waitingScreen: WaitingScreen,
    val startScreen: StartScreen,
    val settingsScreen: SettingsScreen,
    val scannerScreen: ScannerScreen,
    val financeScreen: FinanceScreen,
    val organizerScreen: OrganizerScreen,
)
