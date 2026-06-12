package com.mafia.repositories;

import com.mafia.entities.NightAction;
import com.mafia.entities.Player;
import com.mafia.entities.Room;
import com.mafia.enums.NightActionType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NightActionRepository extends JpaRepository<NightAction, Long> {
    List<NightAction> findByRoomAndRoundNumber(Room room, int roundNumber);

    Optional<NightAction> findByRoomAndRoundNumberAndActorAndActionType(Room room, int roundNumber, Player actor, NightActionType actionType);

    long countByRoomAndRoundNumberAndActionType(Room room, int roundNumber, NightActionType actionType);
}

