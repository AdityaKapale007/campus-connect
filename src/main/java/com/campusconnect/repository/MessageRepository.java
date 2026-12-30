package com.campusconnect.repository;

import com.campusconnect.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationIdOrderByCreatedAtAsc(Long conversationId);
    long countByConversationIdAndSenderIdNotAndReadByRecipientFalse(Long conversationId, Long userId);

    @Query("SELECT COUNT(m) FROM Message m WHERE (m.conversation.participantOne.id = :uid OR m.conversation.participantTwo.id = :uid) " +
           "AND m.sender.id <> :uid AND m.readByRecipient = false")
    long countUnreadForUser(@Param("uid") Long uid);
}
