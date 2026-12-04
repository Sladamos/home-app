package com.sladamos.launcher;

import java.util.List;

public record StartFailureView(StartFailureTexts texts, List<FailureHelp> helps, List<AnswerButton> answers) {

    public StartFailureView {
        helps = List.copyOf(helps);
        answers = List.copyOf(answers);
    }
}
