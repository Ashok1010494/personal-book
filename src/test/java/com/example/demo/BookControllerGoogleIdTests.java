package com.example.demo;

import com.example.demo.db.Book;
import com.example.demo.db.BookRepository;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookControllerGoogleIdTests {

    static MockWebServer server;

    @BeforeAll
    static void startServer() throws IOException {
        server = new MockWebServer();
        server.start();
    }

    @AfterAll
    static void stopServer() throws IOException {
        server.shutdown();
    }

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("google.books.base-url", () -> server.url("/").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void setup() {
        bookRepository.deleteAll();
    }

    @Test
    void postBooksByGoogleId_persistsBook() throws Exception {
        enqueueJson(Paths.get("src", "test", "resources", "volume-effectivejava.json"));

        mockMvc.perform(post("/books/12muzgEACAAJ"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("12muzgEACAAJ"))
                .andExpect(jsonPath("$.title").value("Effective Java"))
                .andExpect(jsonPath("$.author").value("Joshua Bloch"))
                .andExpect(jsonPath("$.pageCount").value(416));

        Book saved = bookRepository.findById("12muzgEACAAJ").orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("Effective Java");
        assertThat(saved.getAuthor()).isEqualTo("Joshua Bloch");
        assertThat(saved.getPageCount()).isEqualTo(416);
    }

    @Test
    void postBooksByGoogleId_missingData_returnsBadRequest() throws Exception {
        enqueueJson(Paths.get("src", "test", "resources", "volume-missing-title.json"));

        mockMvc.perform(post("/books/missing-title"))
                .andExpect(status().isBadRequest());

        assertThat(bookRepository.count()).isZero();
    }

    @Test
    void postBooksByGoogleId_missingAuthors_returnsBadRequest() throws Exception {
        enqueueJson(Paths.get("src", "test", "resources", "volume-missing-authors.json"));

        mockMvc.perform(post("/books/missing-authors"))
                .andExpect(status().isBadRequest());

        assertThat(bookRepository.count()).isZero();
    }

    @Test
    void googleSearch_passthrough_returnsGoogleSchema() throws Exception {
        enqueueJson(Paths.get("src", "test", "resources", "effectivejava.json"));

        mockMvc.perform(get("/google")
                        .param("q", "effective+java")
                        .param("maxResults", "5")
                        .param("startIndex", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("books#volumes"))
                .andExpect(jsonPath("$.items[0].volumeInfo.title").value("Effective Java"));
    }

    private void enqueueJson(Path path) throws IOException {
        String body = Files.readString(path);
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(body));
    }
}
