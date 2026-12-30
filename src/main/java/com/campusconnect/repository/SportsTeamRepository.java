package com.campusconnect.repository;

import com.campusconnect.entity.SportsTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SportsTeamRepository extends JpaRepository<SportsTeam, Long> {
    List<SportsTeam> findAllByOrderByPointsDescWinsDesc();
}
