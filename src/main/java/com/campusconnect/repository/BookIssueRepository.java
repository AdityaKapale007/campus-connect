package com.campusconnect.repository;

import com.campusconnect.entity.BookIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookIssueRepository extends JpaRepository<BookIssue, Long> {
    List<BookIssue> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<BookIssue> findAllByOrderByCreatedAtDesc();
}
