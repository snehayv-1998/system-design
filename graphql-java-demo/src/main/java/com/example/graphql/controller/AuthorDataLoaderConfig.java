package com.example.graphql.controller;

import com.example.graphql.model.Author;
import com.example.graphql.service.AuthorService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import reactor.core.publisher.Mono;

import java.util.Set;

@Configuration
public class AuthorDataLoaderConfig {

    @Bean
    public BatchLoaderRegistry authorDataLoaderRegistry(AuthorService authorService) {
        BatchLoaderRegistry registry = new org.springframework.graphql.execution.DefaultBatchLoaderRegistry();

        registry.forTypePair(Long.class, Author.class).registerMappedBatchLoader((ids, environment) -> {
            System.out.println("DataLoader author batch: ids=" + ids);
            return Mono.fromCallable(() -> authorService.findByIds(ids));
        });

        return registry;
    }
}
