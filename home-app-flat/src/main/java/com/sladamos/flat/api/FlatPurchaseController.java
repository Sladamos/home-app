package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutFlatPurchaseRequest;
import com.sladamos.flat.application.preference.FlatPurchaseService;
import com.sladamos.flat.application.preference.FlatPurchaseView;
import com.sladamos.flat.domain.purchase.Purchase;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/purchase", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flat purchase")
public class FlatPurchaseController {

    private final FlatPurchaseService flatPurchaseService;
    private final FlatPreferencesRequestMapper flatPreferencesRequestMapper;

    public FlatPurchaseController(
            FlatPurchaseService flatPurchaseService, FlatPreferencesRequestMapper flatPreferencesRequestMapper) {
        this.flatPurchaseService = flatPurchaseService;
        this.flatPreferencesRequestMapper = flatPreferencesRequestMapper;
    }

    @GetMapping
    public FlatPurchaseView flatPurchase() {
        return flatPurchaseService.current();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void putFlatPurchase(@RequestBody PutFlatPurchaseRequest request) {
        Purchase purchase = flatPreferencesRequestMapper.purchase(request);
        flatPurchaseService.put(purchase);
    }
}
