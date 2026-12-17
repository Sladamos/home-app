package com.sladamos.core.notice;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DesktopNoticeBoard {

    private final List<DesktopNotice> waiting = new ArrayList<>();
    private Optional<DesktopNoticeSink> sink = Optional.empty();

    public synchronized void post(DesktopNotice notice) {
        sink.ifPresentOrElse(present -> present.show(notice), () -> waiting.add(notice));
    }

    public synchronized void attach(DesktopNoticeSink newSink) {
        sink = Optional.of(newSink);
        waiting.forEach(newSink::show);
        waiting.clear();
    }
}
