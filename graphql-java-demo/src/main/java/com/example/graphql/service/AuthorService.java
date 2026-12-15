package com.example.graphql.service;

import com.example.graphql.model.Author;
import com.example.graphql.repository.AuthorRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AuthorService {
    private final AuthorRepository repository;

    public AuthorService(AuthorRepository repository) {
        this.repository = repository;
    }

    public Author findOrCreate(String name) {
        return repository.findByName(name)
            .orElseGet(() -> repository.save(new Author(name)));
    }

    // UNSAFE: called once per book, demonstrating the N+1 problem.
    public Author findByIdUnsafe(Long id) {
        System.out.println("N+1 author query: id=" + id);
        return repository.findById(id).orElse(null);
    }

    // SAFE: one SQL query for every author ID in the current GraphQL batch.
    public Map<Long, Author> findByIds(Collection<Long> ids) {
        System.out.println("Batched author query: ids=" + ids);
        return repository.findAllById(ids).stream()
            .collect(Collectors.toMap(Author::getId, Function.identity()));
    }

    public List<Author> findAll() {
        return repository.findAll();
    }
}
