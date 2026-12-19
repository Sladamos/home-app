package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(name = "PutOrganizerStickyNoteOrderRequest")
public record PutStickyNoteOrderRequest(List<UUID> noteIds) {}
