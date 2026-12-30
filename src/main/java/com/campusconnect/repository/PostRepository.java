package com.campusconnect.repository;

import com.campusconnect.entity.Post;
import com.campusconnect.entity.enums.Enums.PostCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {
    @Query("SELECT p FROM Post p WHERE (:includeHidden = true OR p.hidden = false) " +
           "AND (:category IS NULL OR p.category = :category) " +
           "AND (:deptId IS NULL OR p.department.id = :deptId) " +
           "AND (:q IS NULL OR LOWER(p.content) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(COALESCE(p.title,'')) LIKE LOWER(CONCAT('%',:q,'%'))) " +
           "ORDER BY p.createdAt DESC")
    Page<Post> search(@Param("includeHidden") boolean includeHidden, @Param("category") PostCategory category,
                      @Param("deptId") Long deptId, @Param("q") String q, Pageable pageable);
    long countByFlaggedTrue();
}
