package com.sladamos.book.legacy;

import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.GenreEntity;
import com.sladamos.book.legacy.repository.AuthorRepository;
import com.sladamos.book.legacy.repository.BookEntityRepository;
import com.sladamos.book.legacy.repository.GenreRepository;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class BookBackupService {

    private static final Logger log = LoggerFactory.getLogger(BookBackupService.class);

    private final BookEntityRepository bookEntityRepository;

    private final AuthorRepository authorRepository;

    private final GenreRepository genreRepository;

    private final ObjectMapper objectMapper;

    public BookBackupService(
            BookEntityRepository bookEntityRepository,
            AuthorRepository authorRepository,
            GenreRepository genreRepository,
            ObjectMapper objectMapper) {
        this.bookEntityRepository = bookEntityRepository;
        this.authorRepository = authorRepository;
        this.genreRepository = genreRepository;
        this.objectMapper = objectMapper;
    }

    private final String defaultPath = System.getenv("LOCALAPPDATA") + File.separator + "HomeAppBooks" + File.separator
            + "data" + File.separator + "backup" + File.separator + "book_backup.json";

    @Transactional
    public void createBackup(String filePath) throws IOException {
        String targetPath = resolvePath(filePath);
        log.info("Creating backup in: [path: {}]", targetPath);

        List<BookEntity> books = bookEntityRepository.findAll();
        ensureParentDirsExist(targetPath);
        objectMapper.writeValue(new File(targetPath), books);

        log.info("Successfully created backup in: [path: {}]", targetPath);
    }

    @Transactional
    public void restoreBackup(String filePath) throws IOException {
        String targetPath = resolvePath(filePath);
        log.info("Restoring backup from: [path: {}]", targetPath);

        List<BookEntity> booksFromJson = objectMapper.readValue(
                new File(targetPath),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BookEntity.class));

        Map<String, AuthorEntity> uniqueAuthorsCache = new HashMap<>();
        Map<String, GenreEntity> uniqueGenresCache = new HashMap<>();

        for (BookEntity book : booksFromJson) {
            book.setAuthors(processAuthors(book.getAuthors(), uniqueAuthorsCache));
            book.setGenres(processGenres(book.getGenres(), uniqueGenresCache));
        }

        bookEntityRepository.saveAll(booksFromJson);
        log.info("Successfully restored backup from: [path: {}]", targetPath);
    }

    private String resolvePath(String filePath) {
        return (filePath != null && !filePath.isEmpty()) ? filePath : defaultPath;
    }

    private void ensureParentDirsExist(String targetPath) throws IOException {
        Path parentDir = Paths.get(targetPath).getParent();
        if (parentDir != null) {
            log.info("Creating parent directory: [path: {}]", parentDir.toAbsolutePath());
            Files.createDirectories(parentDir);
        }
    }

    private Set<AuthorEntity> processAuthors(Set<AuthorEntity> rawAuthors, Map<String, AuthorEntity> cache) {
        return Optional.ofNullable(rawAuthors).orElse(Collections.emptySet()).stream()
                .map(rawAuthor -> cache.computeIfAbsent(
                        rawAuthor.getName().trim(),
                        name -> authorRepository.findByName(name).orElseGet(() -> {
                            rawAuthor.setId(null);
                            return authorRepository.save(rawAuthor);
                        })))
                .collect(Collectors.toSet());
    }

    private Set<GenreEntity> processGenres(Set<GenreEntity> rawGenres, Map<String, GenreEntity> cache) {
        return Optional.ofNullable(rawGenres).orElse(Collections.emptySet()).stream()
                .map(rawGenre -> cache.computeIfAbsent(
                        rawGenre.getName().trim(),
                        name -> genreRepository.findByName(name).orElseGet(() -> {
                            rawGenre.setId(null);
                            return genreRepository.save(rawGenre);
                        })))
                .collect(Collectors.toSet());
    }
}
