package com.sladamos.flat.application.backup;

public interface FlatContentsRepository {

    FlatContents current();

    FlatPhotoFiles photos();

    void replace(FlatContents contents, FlatPhotoFiles photos);
}
