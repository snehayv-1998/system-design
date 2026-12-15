package com.example.graphql;

import com.example.graphql.service.AuthorService;
import com.example.graphql.service.BookService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoData {
    @Bean
    CommandLineRunner loadBooks(BookService bookService, AuthorService authorService) {
        return args -> {
            var pragmaticAuthor = authorService.findOrCreate("David Thomas and Andrew Hunt");
            var dataAuthor = authorService.findOrCreate("Martin Kleppmann");
            bookService.create("The Pragmatic Programmer", pragmaticAuthor, 1999);
            bookService.create("Designing Data-Intensive Applications", dataAuthor, 2017);
        };
    }
}
