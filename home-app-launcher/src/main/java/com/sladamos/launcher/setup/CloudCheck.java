package com.sladamos.launcher.setup;

public class CloudCheck {

    private final DatabaseCheck databaseCheck;
    private final CoverStorageCheck coverStorageCheck;

    public CloudCheck(DatabaseCheck databaseCheck, CoverStorageCheck coverStorageCheck) {
        this.databaseCheck = databaseCheck;
        this.coverStorageCheck = coverStorageCheck;
    }

    public CheckOutcome check(CloudSettings cloudSettings) {
        CheckOutcome databaseOutcome = databaseCheck.check(cloudSettings.database());
        if (!databaseOutcome.connected() || !cloudSettings.coversInCloud()) {
            return databaseOutcome;
        }
        return coverStorageCheck.check(cloudSettings.coverStorage());
    }
}
