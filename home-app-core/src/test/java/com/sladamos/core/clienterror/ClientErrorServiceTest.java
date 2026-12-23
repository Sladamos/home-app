package com.sladamos.core.clienterror;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.core.clienterror.api.ClientErrorMapper;
import com.sladamos.core.clienterror.api.ClientErrorRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ClientErrorServiceTest {

    private final ClientErrorService clientErrorService = new ClientErrorService();
    private final ClientErrorMapper clientErrorMapper = new ClientErrorMapper();

    @Test
    void logsAnErrorOfTheBrowserWithItsPageAndStack(CapturedOutput output) {
        ClientErrorRequest request =
                new ClientErrorRequest("TypeError: cover is null", "at BookCard.render", "/books/shelf");

        ClientError clientError = clientErrorMapper.toCommand(request);
        clientErrorService.report(clientError);

        assertThat(output).contains("Browser error on /books/shelf: TypeError: cover is null", "at BookCard.render");
    }

    @Test
    void shortensAVeryLongStack(CapturedOutput output) {
        ClientErrorRequest request = new ClientErrorRequest("Boom", "x".repeat(20_000), "/books");

        ClientError clientError = clientErrorMapper.toCommand(request);
        clientErrorService.report(clientError);

        assertThat(output).contains("Browser error on /books: Boom").doesNotContain("x".repeat(8001));
    }

    @Test
    void logsAnErrorWithoutStackOrPage(CapturedOutput output) {
        ClientErrorRequest request = new ClientErrorRequest("Boom", null, null);

        ClientError clientError = clientErrorMapper.toCommand(request);
        clientErrorService.report(clientError);

        assertThat(output).contains("Browser error on an unknown page: Boom");
    }
}
