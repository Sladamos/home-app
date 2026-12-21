package com.sladamos.flat.api;

import com.sladamos.flat.application.flat.FlatTrashService;
import com.sladamos.flat.application.flat.TrashedFlatView;
import com.sladamos.flat.domain.flat.FlatId;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flat trash")
public class FlatTrashController {

    private final FlatTrashService flatTrashService;

    public FlatTrashController(FlatTrashService flatTrashService) {
        this.flatTrashService = flatTrashService;
    }

    @GetMapping
    public List<TrashedFlatView> trashedFlats() {
        return flatTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveFlatToTrash(@PathVariable UUID id) {
        flatTrashService.moveToTrash(new FlatId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreFlat(@PathVariable UUID id) {
        flatTrashService.restore(new FlatId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void emptyFlatTrash() {
        flatTrashService.empty();
    }
}
