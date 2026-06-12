package com.mafia.repositories;

import com.mafia.entities.Player;
import com.mafia.entities.Room;
import com.mafia.entities.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByRoomOrderByJoinedAtAsc(Room room);

    List<Player> findByRoomAndAliveTrue(Room room);

    Optional<Player> findByRoomAndUser(Room room, User user);

    boolean existsByRoomAndUser(Room room, User user);
}

