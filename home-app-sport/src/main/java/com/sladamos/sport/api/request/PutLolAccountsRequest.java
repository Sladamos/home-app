package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "PutSportLolAccountsRequest",
        requiredProperties = {"accounts"})
public record PutLolAccountsRequest(List<LolAccountRequest> accounts) {

    public PutLolAccountsRequest {
        accounts = accounts == null ? List.of() : accounts.stream().toList();
    }
}
