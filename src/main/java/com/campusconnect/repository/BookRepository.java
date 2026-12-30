package com.campusconnect.repository;

import com.campusconnect.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {
    boolean existsByIsbnIgnoreCase(String isbn);
    @Query("SELECT b FROM Book b WHERE (:category IS NULL OR LOWER(b.category) = LOWER(:category)) " +
           "AND (:q IS NULL OR LOWER(b.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(b.author) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(b.isbn) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY b.title ASC")
    Page<Book> search(@Param("category") String category, @Param("q") String q, Pageable pageable);
}
