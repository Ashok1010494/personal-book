package com.example.demo.service;

import com.example.demo.db.Book;
import com.example.demo.db.BookRepository;
import com.example.demo.google.GoogleBook;
import com.example.demo.google.GoogleBookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BookService {
    private static final Logger log = LoggerFactory.getLogger(BookService.class);
    private final BookRepository bookRepository;
    private final GoogleBookService googleBookService;

    public BookService(BookRepository bookRepository, GoogleBookService googleBookService) {
        this.bookRepository = bookRepository;
        this.googleBookService = googleBookService;
    }

    @Transactional(readOnly = true)
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    @Transactional
    public Book addBookFromGoogleId(String googleId) {
        GoogleBook.Item item;
        try {
            item = googleBookService.fetchVolumeById(googleId);
        } catch (RestClientException ex) {
            log.warn("Failed to fetch Google volume {}", googleId, ex);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to fetch book from Google", ex);
        }

        if (item == null || item.volumeInfo() == null) {
            log.warn("Google volume {} returned no volumeInfo", googleId);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing book details from Google");
        }

        GoogleBook.VolumeInfo volumeInfo = item.volumeInfo();
        String title = volumeInfo.title();
        String author = firstAuthor(volumeInfo.authors());
        if (title == null || title.isBlank() || author == null || author.isBlank()) {
            log.warn("Google volume {} missing required fields title/author", googleId);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing required book fields");
        }

        String id = item.id() != null ? item.id() : googleId;
        Book book = new Book(id, title, author);
        book.setPageCount(volumeInfo.pageCount());
        return bookRepository.save(book);
    }

    private String firstAuthor(List<String> authors) {
        if (authors == null || authors.isEmpty()) {
            return null;
        }
        return authors.get(0);
    }
}
