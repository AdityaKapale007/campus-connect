package com.campusconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "sports_teams")
public class SportsTeam extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 80)
    private String sport;

    @Column(name = "coach_name", length = 150)
    private String coachName;

    @Column(name = "captain_name", length = 150)
    private String captainName;

    @Column(name = "practice_schedule", length = 200)
    private String practiceSchedule;

    @Column(name = "matches_played", nullable = false)
    private int matchesPlayed = 0;

    @Column(nullable = false)
    private int wins = 0;

    @Column(nullable = false)
    private int points = 0;

    @Column(name = "upcoming_tournament", length = 200)
    private String upcomingTournament;

    @Column(name = "recent_result", length = 200)
    private String recentResult;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSport() { return sport; }
    public void setSport(String sport) { this.sport = sport; }
    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }
    public String getCaptainName() { return captainName; }
    public void setCaptainName(String captainName) { this.captainName = captainName; }
    public String getPracticeSchedule() { return practiceSchedule; }
    public void setPracticeSchedule(String practiceSchedule) { this.practiceSchedule = practiceSchedule; }
    public int getMatchesPlayed() { return matchesPlayed; }
    public void setMatchesPlayed(int matchesPlayed) { this.matchesPlayed = matchesPlayed; }
    public int getWins() { return wins; }
    public void setWins(int wins) { this.wins = wins; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public String getUpcomingTournament() { return upcomingTournament; }
    public void setUpcomingTournament(String upcomingTournament) { this.upcomingTournament = upcomingTournament; }
    public String getRecentResult() { return recentResult; }
    public void setRecentResult(String recentResult) { this.recentResult = recentResult; }
}
