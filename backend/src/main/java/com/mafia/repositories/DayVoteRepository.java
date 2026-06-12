package com.mafia.repositories;

import com.mafia.entities.DayVote;
import com.mafia.entities.Player;
import com.mafia.entities.Room;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DayVoteRepository extends JpaRepository<DayVote, Long> {
    List<DayVote> findByRoomAndRoundNumber(Room room, int roundNumber);

    Optional<DayVote> findByRoomAndRoundNumberAndVoter(Room room, int roundNumber, Player voter);

    long countByRoomAndRoundNumber(Room room, int roundNumber);
}

