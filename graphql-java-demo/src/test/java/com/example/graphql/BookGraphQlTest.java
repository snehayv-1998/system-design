package com.example.graphql;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;

@SpringBootTest
@AutoConfigureGraphQlTester
class BookGraphQlTest {

    @Autowired
    ExecutionGraphQlServiceTester graphQlTester;

    @Test
    void returnsDemoBooks() {
        graphQlTester.document("""
            query {
              books {
                id
                title
                author { name }
                year
              }
            }
            """).execute()
            .path("books[*].title")
            .entityList(String.class)
            .satisfies(list -> org.assertj.core.api.Assertions.assertThat(list)
                .contains("The Pragmatic Programmer"));
    }

    @Test
    void createsAndReturnsABook() {
        graphQlTester.document("""
            mutation {
              createBook(input: {title: "Test Driven Development", author: "Kent Beck", year: 2002}) {
                id
                title
                author { name }
              }
            }
            """).execute()
            .path("createBook.title").entity(String.class).isEqualTo("Test Driven Development")
            .path("createBook.author.name").entity(String.class).isEqualTo("Kent Beck");
    }
}
