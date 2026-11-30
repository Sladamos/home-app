package com.sladamos.book.legacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.GenreEntity;
import com.sladamos.book.legacy.repository.AuthorRepository;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import com.sladamos.book.legacy.repository.GenreRepository;
import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.type.CollectionType;
import tools.jackson.databind.type.TypeFactory;

@ExtendWith(MockitoExtension.class)
class BookBackupServiceTest {

    @Mock
    private BookEntityRepository bookEntityRepository;

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private TypeFactory typeFactory;

    @InjectMocks
    private BookBackupService backupService;

    @Test
    void shouldProperlyCreateBackupWithProvidedPath() throws Exception {
        List<BookEntity> books = List.of(new BookEntity());
        when(bookEntityRepository.findAll()).thenReturn(books);

        backupService.createBackup("custom.json");

        verify(bookEntityRepository).findAll();
        verify(objectMapper).writeValue(any(File.class), eq(books));
    }

    @Test
    void shouldProperlyCreateBackupWithDefaultPathWhenPathIsNull() throws Exception {
        List<BookEntity> books = List.of(new BookEntity());
        when(bookEntityRepository.findAll()).thenReturn(books);

        backupService.createBackup(null);

        verify(bookEntityRepository).findAll();
        verify(objectMapper).writeValue(any(File.class), eq(books));
    }

    @Test
    void shouldRestoreBackupAndHandleNullCollectionsGracefully() throws Exception {
        BookEntity bookWithNulls =
                new BookEntityBuilder().authors(null).genres(null).build();
        List<BookEntity> mockedBooksFromJson = List.of(bookWithNulls);

        CollectionType collectionType = mock(CollectionType.class);
        when(objectMapper.getTypeFactory()).thenReturn(typeFactory);
        when(typeFactory.constructCollectionType(List.class, BookEntity.class)).thenReturn(collectionType);
        when(objectMapper.readValue(any(File.class), eq(collectionType))).thenReturn(mockedBooksFromJson);

        backupService.restoreBackup("test.json");

        verify(bookEntityRepository).saveAll(mockedBooksFromJson);
        verifyNoInteractions(authorRepository);
        verifyNoInteractions(genreRepository);
    }

    @Test
    void shouldRestoreBackupAndDeduplicateAuthorsAndGenres() throws Exception {
        AuthorEntity author1 = new AuthorEntity("Stephen King");
        AuthorEntity author2 = new AuthorEntity("Stephen King");
        GenreEntity genre1 = new GenreEntity("Horror");
        GenreEntity genre2 = new GenreEntity("Horror");

        BookEntity book1 = new BookEntityBuilder()
                .authors(Set.of(author1))
                .genres(Set.of(genre1))
                .build();
        BookEntity book2 = new BookEntityBuilder()
                .authors(Set.of(author2))
                .genres(Set.of(genre2))
                .build();
        List<BookEntity> mockedBooksFromJson = List.of(book1, book2);

        CollectionType collectionType = mock(CollectionType.class);
        when(objectMapper.getTypeFactory()).thenReturn(typeFactory);
        when(typeFactory.constructCollectionType(List.class, BookEntity.class)).thenReturn(collectionType);
        when(objectMapper.readValue(any(File.class), eq(collectionType))).thenReturn(mockedBooksFromJson);

        when(authorRepository.findByName("Stephen King")).thenReturn(Optional.empty());
        when(authorRepository.save(author1)).thenReturn(author1);

        when(genreRepository.findByName("Horror")).thenReturn(Optional.empty());
        when(genreRepository.save(genre1)).thenReturn(genre1);

        backupService.restoreBackup("test.json");

        verify(bookEntityRepository).saveAll(mockedBooksFromJson);

        verify(authorRepository, times(1)).findByName("Stephen King");
        verify(authorRepository, times(1)).save(any(AuthorEntity.class));

        verify(genreRepository, times(1)).findByName("Horror");
        verify(genreRepository, times(1)).save(any(GenreEntity.class));

        assertThat(book1.getAuthors()).containsExactlyElementsOf(book2.getAuthors());
        assertThat(book1.getGenres()).containsExactlyElementsOf(book2.getGenres());
    }
}
