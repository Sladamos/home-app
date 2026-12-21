package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutOwnFurnitureRequest;
import com.sladamos.flat.application.PutOutcome;
import com.sladamos.flat.application.plan.FlatFurnitureService;
import com.sladamos.flat.domain.plan.OwnFurniture;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/own-furniture", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Own furniture")
public class FlatFurnitureController {

    private final FlatFurnitureService flatFurnitureService;

    public FlatFurnitureController(FlatFurnitureService flatFurnitureService) {
        this.flatFurnitureService = flatFurnitureService;
    }

    @GetMapping
    public List<OwnFurniture> ownFurniture() {
        return flatFurnitureService.all();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> putOwnFurniture(@PathVariable UUID id, @RequestBody PutOwnFurnitureRequest request) {
        OwnFurniture furniture =
                new OwnFurniture(id, request.name(), request.look(), request.color(), request.size());
        PutOutcome outcome = flatFurnitureService.put(furniture);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeOwnFurniture(@PathVariable UUID id) {
        flatFurnitureService.remove(id);
    }
}
