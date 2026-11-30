package com.sladamos.book.legacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.*;

import com.sladamos.book.legacy.dto.GetBookResponse;
import com.sladamos.book.legacy.dto.GetBooksResponse;
import com.sladamos.book.legacy.dto.PatchBookRequest;
import com.sladamos.book.legacy.dto.PutBookRequest;
import com.sladamos.book.legacy.functions.BookToResponseFunction;
import com.sladamos.book.legacy.functions.BooksToResponseFunction;
import com.sladamos.book.legacy.functions.RequestToBookFunction;
import com.sladamos.book.legacy.functions.RequestToUpdateBookFunction;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.common.exception.DuplicationException;
import com.sladamos.common.exception.NotFoundException;
import com.sladamos.common.exception.ValidationException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class BookControllerTest {

    @Mock
    private BookService service;

    @Mock
    private BooksToResponseFunction booksToResponse;

    @Mock
    private BookToResponseFunction bookToResponse;

    @Mock
    private RequestToBookFunction requestToBook;

    @Mock
    private RequestToUpdateBookFunction requestToUpdateBook;

    @InjectMocks
    private BookController controller;

    @Test
    void shouldReturnBooksProperly() {
        BookEntity book =
                new BookEntityBuilder().id(UUID.randomUUID()).title("A").build();
        List<BookEntity> books = List.of(book);
        GetBooksResponse response = new GetBooksResponse(List.of());
        when(service.getAllBooks()).thenReturn(books);
        when(booksToResponse.apply(books)).thenReturn(response);

        GetBooksResponse result = controller.getBooks();

        assertThat(result).isSameAs(response);
    }

    @Test
    void shouldPutBookProperly() throws ValidationException {
        UUID id = UUID.randomUUID();
        PutBookRequest req = putRequest("T");
        BookEntity book = new BookEntityBuilder().id(id).title("T").build();
        when(requestToBook.apply(id, req)).thenReturn(book);

        controller.putBook(id, req);

        verify(service).createBook(book);
    }

    @Test
    void shouldPatchExistingBook() throws NotFoundException, ValidationException {
        UUID id = UUID.randomUUID();
        PatchBookRequest req = patchRequest("T2");
        BookEntity book = new BookEntityBuilder().id(id).title("T1").build();
        BookEntity updated = new BookEntityBuilder().id(id).title("T2").build();

        when(service.getBookById(id)).thenReturn(book);
        when(requestToUpdateBook.apply(book, req)).thenReturn(updated);

        controller.patchBook(id, req);

        verify(service).updateBook(updated);
    }

    @Test
    void shouldDeleteExistingBook() throws NotFoundException {
        UUID id = UUID.randomUUID();

        doNothing().when(service).deleteBook(id);

        controller.deleteBook(id);

        verify(service).deleteBook(id);
    }

    @Test
    void shouldDuplicateExistingBook() throws NotFoundException, ValidationException, DuplicationException {
        UUID id = UUID.randomUUID();
        BookEntity book = new BookEntityBuilder().id(id).title("A").build();
        GetBookResponse response = bookResponse(id, "A");

        when(service.duplicateBook(id)).thenReturn(book);
        when(bookToResponse.apply(book)).thenReturn(response);

        GetBookResponse duplicatedBook = controller.duplicateBook(id);

        assertAll(() -> assertThat(duplicatedBook).isSameAs(response), () -> verify(service)
                .duplicateBook(id));
    }

    @Test
    void shouldThrowResponseStatusExceptionWhenPatchBookNotFound() throws NotFoundException {
        UUID id = UUID.randomUUID();
        PatchBookRequest req = patchRequest("T2");
        when(service.getBookById(id)).thenThrow(new NotFoundException("not found"));

        assertThatThrownBy(() -> controller.patchBook(id, req))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void shouldThrowResponseStatusExceptionWhenPatchNotValidBook() throws NotFoundException, ValidationException {
        UUID id = UUID.randomUUID();
        PatchBookRequest req = patchRequest("T2");
        BookEntity book = new BookEntityBuilder().id(id).title("T1").build();
        BookEntity updated = new BookEntityBuilder().id(id).title("T2").build();

        when(service.getBookById(id)).thenReturn(book);
        when(requestToUpdateBook.apply(book, req)).thenReturn(updated);
        doThrow(new ValidationException(Set.of())).when(service).updateBook(updated);

        assertThatThrownBy(() -> controller.patchBook(id, req))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("400");
    }

    @Test
    void shouldThrowResponseStatusExceptionWhenDeletedBookNotFound() throws NotFoundException {
        UUID id = UUID.randomUUID();
        doThrow(new NotFoundException("not found")).when(service).deleteBook(id);

        assertThatThrownBy(() -> controller.deleteBook(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void shouldThrowResponseStatusExceptionWhenDuplicateBookNotFound()
            throws NotFoundException, ValidationException, DuplicationException {
        UUID id = UUID.randomUUID();
        doThrow(new NotFoundException("not found")).when(service).duplicateBook(id);

        assertThatThrownBy(() -> controller.duplicateBook(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void shouldThrowResponseStatusExceptionWhenDuplicateFailsValidation()
            throws NotFoundException, ValidationException, DuplicationException {
        UUID id = UUID.randomUUID();
        doThrow(new ValidationException(Set.of())).when(service).duplicateBook(id);

        assertThatThrownBy(() -> controller.duplicateBook(id))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("400");
    }

    private PutBookRequest putRequest(String title) {
        return new PutBookRequest(title, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    private PatchBookRequest patchRequest(String title) {
        return new PatchBookRequest(title, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    private GetBookResponse bookResponse(UUID id, String title) {
        return new GetBookResponse(
                id, title, null, null, null, null, null, null, null, false, null, null, null, null, null, null);
    }
}
