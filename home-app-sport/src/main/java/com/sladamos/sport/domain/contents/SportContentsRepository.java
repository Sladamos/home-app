package com.sladamos.sport.domain.contents;

public interface SportContentsRepository {

    SportContents current();

    void replace(SportContents contents);
}
