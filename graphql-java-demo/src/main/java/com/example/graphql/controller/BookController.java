package com.example.graphql.controller;

import com.example.graphql.model.Author;
import com.example.graphql.model.Book;
import com.example.graphql.service.AuthorService;
import com.example.graphql.service.BookService;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Controller
public class BookController {
    private final BookService bookService;
    private final AuthorService authorService;

    public BookController(BookService bookService, AuthorService authorService) {
        this.bookService = bookService;
        this.authorService = authorService;
    }

    @QueryMapping
    public List<Book> books() {
        return bookService.findAll();
    }

    @QueryMapping
    public Book bookById(@Argument Long id) {
        return bookService.findById(id).orElse(null);
    }

    @SchemaMapping(typeName = "Book", field = "author")
    public Mono<Author> author(Book book, DataLoader<Long, Author> authors) {
        return Mono.fromFuture(authors.load(book.getAuthor().getId()));
    }

    @SchemaMapping(typeName = "Book", field = "authorUnsafe")
    public Author authorUnsafe(Book book) {
        return authorService.findByIdUnsafe(book.getAuthor().getId());
    }

    @SchemaMapping(typeName = "Book", field = "authorDataLoader")
    public Mono<Author> authorDataLoader(Book book, DataLoader<Long, Author> authors) {
        return Mono.fromFuture(authors.load(book.getAuthor().getId()));
    }

    @MutationMapping
    public Book createBook(@Argument CreateBookInput input) {
        Author author = authorService.findOrCreate(input.author());
        return bookService.create(input.title(), author, input.year());
    }

    @MutationMapping
    public Book updateBook(@Argument Long id, @Argument UpdateBookInput input) {
        Author author = input.author() == null ? null : authorService.findOrCreate(input.author());
        return bookService.update(id, input.title(), author, input.year()).orElse(null);
    }

    @MutationMapping
    public boolean deleteBook(@Argument Long id) {
        return bookService.delete(id);
    }

    public record CreateBookInput(String title, String author, Integer year) {}
    public record UpdateBookInput(String title, String author, Integer year) {}
}
