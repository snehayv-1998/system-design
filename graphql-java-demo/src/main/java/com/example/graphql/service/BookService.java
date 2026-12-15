package com.example.graphql.service;

import com.example.graphql.model.Author;
import com.example.graphql.model.Book;
import com.example.graphql.repository.BookRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BookService {
    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> findAll() {
        return repository.findAll();
    }

    public Optional<Book> findById(Long id) {
        return repository.findById(id);
    }

    public Book create(String title, Author author, Integer year) {
        return repository.save(new Book(title, author, year));
    }

    public Optional<Book> update(Long id, String title, Author author, Integer year) {
        return repository.findById(id).map(book -> {
            if (title != null) book.setTitle(title);
            if (author != null) book.setAuthor(author);
            if (year != null) book.setYear(year);
            return repository.save(book);
        });
    }

    public boolean delete(Long id) {
        if (!repository.existsById(id)) return false;
        repository.deleteById(id);
        return true;
    }
}
