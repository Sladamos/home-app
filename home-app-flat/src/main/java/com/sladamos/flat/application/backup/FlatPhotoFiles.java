package com.sladamos.flat.application.backup;

import java.util.Map;

public record FlatPhotoFiles(Map<String, byte[]> contentById) {}
