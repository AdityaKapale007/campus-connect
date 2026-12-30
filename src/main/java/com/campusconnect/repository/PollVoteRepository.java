package com.campusconnect.repository;

import com.campusconnect.entity.PollVote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PollVoteRepository extends JpaRepository<PollVote, Long> {
    Optional<PollVote> findByPostIdAndUserId(Long postId, Long userId);
    boolean existsByPostIdAndUserId(Long postId, Long userId);
}
