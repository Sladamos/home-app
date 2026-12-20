package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerPatchCompletionRequest")
public record PatchCompletionRequest(Boolean forgotten) {}
