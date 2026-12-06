package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class UncaughtFailureLogTest {

    @Test
    void shouldLogFailureThatStoppedThread(CapturedOutput output) throws InterruptedException {
        Thread thread = new Thread(() -> {
            throw new IllegalStateException("tray is gone");
        });
        thread.setName("tray-worker");
        thread.setUncaughtExceptionHandler(new UncaughtFailureLog());

        thread.start();
        thread.join();

        assertThat(output).contains("Thread tray-worker stopped with an uncaught failure", "tray is gone");
    }
}
