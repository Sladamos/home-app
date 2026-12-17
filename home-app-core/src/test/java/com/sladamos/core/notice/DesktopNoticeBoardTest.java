package com.sladamos.core.notice;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DesktopNoticeBoardTest {

    private static final DesktopNotice REMINDER = new DesktopNotice("Odebrać paczkę", "Dziś 18:00", "/organizer/");

    private final DesktopNoticeBoard board = new DesktopNoticeBoard();
    private final List<DesktopNotice> shown = new ArrayList<>();

    @Test
    void keepsNoticesUntilSomethingCanShowThem() {
        board.post(REMINDER);

        board.attach(shown::add);

        assertThat(shown).containsExactly(REMINDER);
    }

    @Test
    void showsNoticesRightAwayOnceAttached() {
        board.attach(shown::add);

        board.post(REMINDER);
        board.post(REMINDER);

        assertThat(shown).containsExactly(REMINDER, REMINDER);
    }

    @Test
    void showsAKeptNoticeOnlyOnce() {
        board.post(REMINDER);
        board.attach(shown::add);

        board.attach(shown::add);

        assertThat(shown).containsExactly(REMINDER);
    }
}
