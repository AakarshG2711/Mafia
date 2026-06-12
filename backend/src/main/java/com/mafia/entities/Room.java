package com.mafia.entities;

import com.mafia.enums.GamePhase;
import com.mafia.enums.RoomStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "rooms")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_user_id")
    private User host;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.LOBBY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GamePhase phase = GamePhase.LOBBY;

    @Column(nullable = false)
    private int roundNumber = 0;

    @Column(nullable = false)
    private int mafiaCount = 1;

    @Column(nullable = false)
    private int doctorCount = 1;

    @Column(nullable = false)
    private int jesterCount = 1;

    @Column(nullable = false)
    private int dayVoteSeconds = 120;

    private Instant phaseEndsAt;

    @Column(length = 50)
    private String winner;

    @Column(length = 255)
    private String winReason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public User getHost() {
        return host;
    }

    public void setHost(User host) {
        this.host = host;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public GamePhase getPhase() {
        return phase;
    }

    public void setPhase(GamePhase phase) {
        this.phase = phase;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(int roundNumber) {
        this.roundNumber = roundNumber;
    }

    public int getMafiaCount() {
        return mafiaCount;
    }

    public void setMafiaCount(int mafiaCount) {
        this.mafiaCount = mafiaCount;
    }

    public int getDoctorCount() {
        return doctorCount;
    }

    public void setDoctorCount(int doctorCount) {
        this.doctorCount = doctorCount;
    }

    public int getJesterCount() {
        return jesterCount;
    }

    public void setJesterCount(int jesterCount) {
        this.jesterCount = jesterCount;
    }

    public int getDayVoteSeconds() {
        return dayVoteSeconds;
    }

    public void setDayVoteSeconds(int dayVoteSeconds) {
        this.dayVoteSeconds = dayVoteSeconds;
    }

    public Instant getPhaseEndsAt() {
        return phaseEndsAt;
    }

    public void setPhaseEndsAt(Instant phaseEndsAt) {
        this.phaseEndsAt = phaseEndsAt;
    }

    public String getWinner() {
        return winner;
    }

    public void setWinner(String winner) {
        this.winner = winner;
    }

    public String getWinReason() {
        return winReason;
    }

    public void setWinReason(String winReason) {
        this.winReason = winReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

