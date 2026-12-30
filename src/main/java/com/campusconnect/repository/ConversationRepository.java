package com.campusconnect.repository;

import com.campusconnect.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    @Query("SELECT c FROM Conversation c WHERE c.participantOne.id = :userId OR c.participantTwo.id = :userId ORDER BY c.lastMessageAt DESC NULLS LAST, c.updatedAt DESC")
    List<Conversation> findByUserId(@Param("userId") Long userId);

    @Query("SELECT c FROM Conversation c WHERE (c.participantOne.id = :a AND c.participantTwo.id = :b) OR (c.participantOne.id = :b AND c.participantTwo.id = :a)")
    Optional<Conversation> findBetween(@Param("a") Long a, @Param("b") Long b);
}
