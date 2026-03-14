package com.example.demo.service;

import com.example.demo.db.Book;
import com.example.demo.db.BookRepository;
import com.example.demo.google.GoogleBook;
import com.example.demo.google.GoogleBookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTests {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private GoogleBookService googleBookService;

    @InjectMocks
    private BookService bookService;

    @Test
    void addBookFromGoogleId_persistsMappedBook() {
        GoogleBook.VolumeInfo volumeInfo = new GoogleBook.VolumeInfo(
                "Effective Java",
                List.of("Joshua Bloch"),
                null,
                null,
                416,
                null,
                null,
                null,
                null,
                null,
                null
        );
        GoogleBook.Item item = new GoogleBook.Item("12muzgEACAAJ", "link", volumeInfo, null);
        when(googleBookService.fetchVolumeById("12muzgEACAAJ")).thenReturn(item);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book saved = bookService.addBookFromGoogleId("12muzgEACAAJ");

        assertThat(saved.getId()).isEqualTo("12muzgEACAAJ");
        assertThat(saved.getTitle()).isEqualTo("Effective Java");
        assertThat(saved.getAuthor()).isEqualTo("Joshua Bloch");
        assertThat(saved.getPageCount()).isEqualTo(416);
        verify(bookRepository, times(1)).save(any(Book.class));
    }

    @Test
    void addBookFromGoogleId_missingAuthors_throwsBadRequest() {
        GoogleBook.VolumeInfo volumeInfo = new GoogleBook.VolumeInfo(
                "Unknown Book",
                null,
                null,
                null,
                100,
                null,
                null,
                null,
                null,
                null,
                null
        );
        GoogleBook.Item item = new GoogleBook.Item("missing-authors", "link", volumeInfo, null);
        when(googleBookService.fetchVolumeById("missing-authors")).thenReturn(item);

        assertThatThrownBy(() -> bookService.addBookFromGoogleId("missing-authors"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Missing required book fields");

        verify(bookRepository, never()).save(any(Book.class));
    }
}
