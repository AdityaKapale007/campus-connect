package com.campusconnect.repository;

import com.campusconnect.entity.PollOption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PollOptionRepository extends JpaRepository<PollOption, Long> {
    List<PollOption> findByPostIdOrderByIdAsc(Long postId);
}
