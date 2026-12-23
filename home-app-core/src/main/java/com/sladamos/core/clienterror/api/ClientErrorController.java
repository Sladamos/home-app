package com.sladamos.core.clienterror.api;

import com.sladamos.core.clienterror.ClientError;
import com.sladamos.core.clienterror.ClientErrorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/client-errors")
@Tag(name = "Client errors")
public class ClientErrorController {

    private final ClientErrorMapper clientErrorMapper;
    private final ClientErrorService clientErrorService;

    public ClientErrorController(ClientErrorMapper clientErrorMapper, ClientErrorService clientErrorService) {
        this.clientErrorMapper = clientErrorMapper;
        this.clientErrorService = clientErrorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(@RequestBody ClientErrorRequest request) {
        ClientError clientError = clientErrorMapper.toCommand(request);
        clientErrorService.report(clientError);
    }
}
