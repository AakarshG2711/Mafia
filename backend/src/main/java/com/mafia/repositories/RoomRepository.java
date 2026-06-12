package com.mafia.repositories;

import com.mafia.entities.Room;
import com.mafia.enums.GamePhase;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByCode(String code);

    boolean existsByCode(String code);

    List<Room> findByPhaseAndPhaseEndsAtBefore(GamePhase phase, Instant instant);
}

