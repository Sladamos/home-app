package com.sladamos.launcher.update;

import com.sun.jna.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForegroundHandover {

    private static final Logger log = LoggerFactory.getLogger(ForegroundHandover.class);
    private static final String USER32 = "user32";
    private static final String ALLOW_SET_FOREGROUND_WINDOW = "AllowSetForegroundWindow";
    private static final int ANY_PROCESS = -1;
    private static final int REFUSED = 0;

    public ForegroundAnswer allowNextProgramToComeToFront() {
        try {
            Function allowSetForegroundWindow = Function.getFunction(USER32, ALLOW_SET_FOREGROUND_WINDOW);
            int answer = allowSetForegroundWindow.invokeInt(new Object[] {ANY_PROCESS});
            ForegroundAnswer foregroundAnswer = answer == REFUSED ? ForegroundAnswer.REFUSED : ForegroundAnswer.ALLOWED;
            log.info("Letting the installer come to the front: {}", foregroundAnswer);
            return foregroundAnswer;
        } catch (LinkageError error) {
            log.warn("Could not let the installer come to the front", error);
            return ForegroundAnswer.UNAVAILABLE;
        }
    }
}
