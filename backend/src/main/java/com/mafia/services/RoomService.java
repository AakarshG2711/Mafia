package com.mafia.services;

import com.mafia.dtos.CreateRoomRequest;
import com.mafia.dtos.JoinRoomRequest;
import com.mafia.dtos.NightActionRequest;
import com.mafia.dtos.PlayerDto;
import com.mafia.dtos.RoomSettingsRequest;
import com.mafia.dtos.RoomStateDto;
import com.mafia.dtos.VoteRequest;
import com.mafia.entities.DayVote;
import com.mafia.entities.NightAction;
import com.mafia.entities.Player;
import com.mafia.entities.Room;
import com.mafia.entities.User;
import com.mafia.enums.GamePhase;
import com.mafia.enums.NightActionType;
import com.mafia.enums.RoleType;
import com.mafia.enums.RoomStatus;
import com.mafia.enums.WinnerType;
import com.mafia.exceptions.BadRequestException;
import com.mafia.exceptions.ForbiddenException;
import com.mafia.exceptions.NotFoundException;
import com.mafia.repositories.DayVoteRepository;
import com.mafia.repositories.NightActionRepository;
import com.mafia.repositories.PlayerRepository;
import com.mafia.repositories.RoomRepository;
import com.mafia.repositories.UserRepository;
import com.mafia.security.UserPrincipal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final RoomRepository roomRepository;
    private final PlayerRepository playerRepository;
    private final UserRepository userRepository;
    private final NightActionRepository nightActionRepository;
    private final DayVoteRepository dayVoteRepository;
    private final WebSocketBroadcastService broadcastService;
    private final SecureRandom random = new SecureRandom();

    public RoomService(
            RoomRepository roomRepository,
            PlayerRepository playerRepository,
            UserRepository userRepository,
            NightActionRepository nightActionRepository,
            DayVoteRepository dayVoteRepository,
            WebSocketBroadcastService broadcastService
    ) {
        this.roomRepository = roomRepository;
        this.playerRepository = playerRepository;
        this.userRepository = userRepository;
        this.nightActionRepository = nightActionRepository;
        this.dayVoteRepository = dayVoteRepository;
        this.broadcastService = broadcastService;
    }

    @Transactional
    public RoomStateDto create(CreateRoomRequest request, UserPrincipal principal) {
        User host = currentUser(principal);
        Room room = new Room();
        room.setCode(generateCode());
        room.setHost(host);
        applySettings(room, request.mafiaCount(), request.doctorCount(), request.jesterCount(), request.dayVoteSeconds());
        Room saved = roomRepository.save(room);

        Player player = new Player();
        player.setRoom(saved);
        player.setUser(host);
        playerRepository.save(player);

        RoomStateDto state = state(saved.getCode(), principal);
        broadcastService.broadcast(saved.getCode(), "ROOM_UPDATED", state);
        return state;
    }

    @Transactional
    public RoomStateDto join(JoinRoomRequest request, UserPrincipal principal) {
        Room room = room(request.code());
        if (room.getStatus() != RoomStatus.LOBBY) {
            throw new BadRequestException("Game has already started");
        }

        User user = currentUser(principal);
        if (!playerRepository.existsByRoomAndUser(room, user)) {
            Player player = new Player();
            player.setRoom(room);
            player.setUser(user);
            playerRepository.save(player);
        }

        RoomStateDto state = state(room.getCode(), principal);
        broadcastService.broadcast(room.getCode(), "ROOM_UPDATED", state);
        return state;
    }

    @Transactional(readOnly = true)
    public RoomStateDto state(String code, UserPrincipal principal) {
        Room room = room(code);
        User user = currentUser(principal);
        Player current = playerRepository.findByRoomAndUser(room, user)
                .orElseThrow(() -> new ForbiddenException("You are not in this room"));
        List<Player> players = playerRepository.findByRoomOrderByJoinedAtAsc(room);
        boolean revealAll = room.getStatus() == RoomStatus.FINISHED;

        List<PlayerDto> playerDtos = players.stream()
                .map(player -> PlayerDto.from(
                        player,
                        revealAll || player.getId().equals(current.getId()),
                        player.getUser().getId().equals(room.getHost().getId())
                ))
                .toList();

        Map<Long, Long> votes = new HashMap<>();
        if (room.getPhase() == GamePhase.DAY || room.getStatus() == RoomStatus.FINISHED) {
            dayVoteRepository.findByRoomAndRoundNumber(room, room.getRoundNumber())
                    .forEach(vote -> votes.put(vote.getVoter().getId(), vote.getTarget().getId()));
        }

        return new RoomStateDto(
                room.getCode(),
                room.getStatus(),
                room.getPhase(),
                room.getRoundNumber(),
                room.getMafiaCount(),
                room.getDoctorCount(),
                room.getJesterCount(),
                room.getDayVoteSeconds(),
                room.getPhaseEndsAt(),
                room.getWinner(),
                room.getWinReason(),
                room.getHost().getId().equals(user.getId()),
                current.getId(),
                current.getRole(),
                current.isAlive(),
                playerDtos,
                votes
        );
    }

    @Transactional
    public RoomStateDto updateSettings(String code, RoomSettingsRequest request, UserPrincipal principal) {
        Room room = room(code);
        assertHost(room, principal);
        assertLobby(room);
        applySettings(room, request.mafiaCount(), request.doctorCount(), request.jesterCount(), request.dayVoteSeconds());
        roomRepository.save(room);
        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "ROOM_UPDATED", state);
        return state;
    }

    @Transactional
    public RoomStateDto kick(String code, Long playerId, UserPrincipal principal) {
        Room room = room(code);
        assertHost(room, principal);
        assertLobby(room);
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found"));
        if (!player.getRoom().getId().equals(room.getId())) {
            throw new NotFoundException("Player not found in this room");
        }
        if (player.getUser().getId().equals(room.getHost().getId())) {
            throw new BadRequestException("Host cannot kick themself");
        }
        playerRepository.delete(player);
        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "ROOM_UPDATED", state);
        return state;
    }

    @Transactional
    public RoomStateDto start(String code, UserPrincipal principal) {
        Room room = room(code);
        assertHost(room, principal);
        assertLobby(room);

        List<Player> players = playerRepository.findByRoomOrderByJoinedAtAsc(room);
        int configuredRoles = room.getMafiaCount() + room.getDoctorCount() + room.getJesterCount();
        if (players.size() < 4) {
            throw new BadRequestException("At least 4 players are required");
        }
        if (configuredRoles > players.size()) {
            throw new BadRequestException("Configured roles exceed player count");
        }

        List<RoleType> roles = new ArrayList<>();
        addRoles(roles, RoleType.MAFIA, room.getMafiaCount());
        addRoles(roles, RoleType.DOCTOR, room.getDoctorCount());
        addRoles(roles, RoleType.JESTER, room.getJesterCount());
        addRoles(roles, RoleType.VILLAGER, players.size() - roles.size());
        Collections.shuffle(roles, random);

        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            player.setRole(roles.get(i));
            player.setAlive(true);
            playerRepository.save(player);
        }

        room.setStatus(RoomStatus.IN_PROGRESS);
        room.setPhase(GamePhase.NIGHT);
        room.setRoundNumber(1);
        room.setPhaseEndsAt(null);
        roomRepository.save(room);

        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "GAME_STARTED", state);
        return state;
    }

    @Transactional
    public RoomStateDto nightAction(String code, NightActionRequest request, UserPrincipal principal) {
        Room room = room(code);
        assertPhase(room, GamePhase.NIGHT);
        Player actor = currentPlayer(room, principal);
        Player target = playerInRoom(room, request.targetPlayerId());
        assertAlive(actor);
        assertAlive(target);

        NightActionType actionType;
        if (actor.getRole() == RoleType.MAFIA) {
            actionType = NightActionType.MAFIA_KILL;
        } else if (actor.getRole() == RoleType.DOCTOR) {
            actionType = NightActionType.DOCTOR_SAVE;
        } else {
            throw new ForbiddenException("Only mafia and doctor can act at night");
        }

        NightAction action = nightActionRepository
                .findByRoomAndRoundNumberAndActorAndActionType(room, room.getRoundNumber(), actor, actionType)
                .orElseGet(NightAction::new);
        action.setRoom(room);
        action.setRoundNumber(room.getRoundNumber());
        action.setActor(actor);
        action.setTarget(target);
        action.setActionType(actionType);
        nightActionRepository.save(action);

        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "NIGHT_ACTION_UPDATED", state);
        return state;
    }

    @Transactional
    public RoomStateDto vote(String code, VoteRequest request, UserPrincipal principal) {
        Room room = room(code);
        assertPhase(room, GamePhase.DAY);
        Player voter = currentPlayer(room, principal);
        Player target = playerInRoom(room, request.targetPlayerId());
        assertAlive(voter);
        assertAlive(target);

        DayVote vote = dayVoteRepository
                .findByRoomAndRoundNumberAndVoter(room, room.getRoundNumber(), voter)
                .orElseGet(DayVote::new);
        vote.setRoom(room);
        vote.setRoundNumber(room.getRoundNumber());
        vote.setVoter(voter);
        vote.setTarget(target);
        dayVoteRepository.save(vote);

        if (dayVoteRepository.countByRoomAndRoundNumber(room, room.getRoundNumber()) >= playerRepository.findByRoomAndAliveTrue(room).size()) {
            resolveDay(room);
        }

        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "VOTE_UPDATED", state);
        return state;
    }

    @Transactional
    public RoomStateDto advance(String code, UserPrincipal principal) {
        Room room = room(code);
        assertHost(room, principal);
        if (room.getStatus() != RoomStatus.IN_PROGRESS) {
            throw new BadRequestException("Game is not in progress");
        }

        if (room.getPhase() == GamePhase.NIGHT) {
            resolveNight(room);
        } else if (room.getPhase() == GamePhase.DAY) {
            resolveDay(room);
        } else {
            throw new BadRequestException("Cannot advance this phase");
        }

        RoomStateDto state = state(code, principal);
        broadcastService.broadcast(code, "PHASE_ADVANCED", state);
        return state;
    }

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void resolveExpiredDayTimers() {
        List<Room> expired = roomRepository.findByPhaseAndPhaseEndsAtBefore(GamePhase.DAY, Instant.now());
        for (Room room : expired) {
            if (room.getStatus() == RoomStatus.IN_PROGRESS) {
                resolveDay(room);
                broadcastService.broadcast(room.getCode(), "TIMER_ENDED", null);
            }
        }
    }

    private void resolveNight(Room room) {
        List<NightAction> actions = nightActionRepository.findByRoomAndRoundNumber(room, room.getRoundNumber());
        Optional<Player> killTarget = mostChosenTarget(actions, NightActionType.MAFIA_KILL);
        Optional<Player> savedTarget = mostChosenTarget(actions, NightActionType.DOCTOR_SAVE);

        if (killTarget.isPresent() && savedTarget.map(player -> !player.getId().equals(killTarget.get().getId())).orElse(true)) {
            killTarget.get().setAlive(false);
            playerRepository.save(killTarget.get());
        }

        if (!finishIfWinCondition(room)) {
            room.setPhase(GamePhase.DAY);
            room.setPhaseEndsAt(Instant.now().plusSeconds(room.getDayVoteSeconds()));
            roomRepository.save(room);
        }
    }

    private void resolveDay(Room room) {
        List<DayVote> votes = dayVoteRepository.findByRoomAndRoundNumber(room, room.getRoundNumber());
        Optional<Player> eliminated = dayVoteTarget(votes);

        if (eliminated.isPresent()) {
            Player player = eliminated.get();
            player.setAlive(false);
            playerRepository.save(player);
            if (player.getRole() == RoleType.JESTER) {
                finish(room, WinnerType.JESTER, "The jester was voted out and wins.");
                return;
            }
        }

        if (!finishIfWinCondition(room)) {
            room.setRoundNumber(room.getRoundNumber() + 1);
            room.setPhase(GamePhase.NIGHT);
            room.setPhaseEndsAt(null);
            roomRepository.save(room);
        }
    }

    private boolean finishIfWinCondition(Room room) {
        List<Player> alive = playerRepository.findByRoomAndAliveTrue(room);
        long mafia = alive.stream().filter(player -> player.getRole() == RoleType.MAFIA).count();
        long nonMafia = alive.size() - mafia;
        if (mafia == 0) {
            finish(room, WinnerType.TOWN, "All mafia members have been eliminated.");
            return true;
        }
        if (mafia >= nonMafia) {
            finish(room, WinnerType.MAFIA, "Mafia count is greater than or equal to the remaining town.");
            return true;
        }
        return false;
    }

    private void finish(Room room, WinnerType winner, String reason) {
        room.setStatus(RoomStatus.FINISHED);
        room.setPhase(GamePhase.FINISHED);
        room.setWinner(winner.name());
        room.setWinReason(reason);
        room.setPhaseEndsAt(null);
        roomRepository.save(room);
    }

    private Optional<Player> mostChosenTarget(List<NightAction> actions, NightActionType actionType) {
        Map<Player, Integer> counts = new HashMap<>();
        actions.stream()
                .filter(action -> action.getActionType() == actionType)
                .forEach(action -> counts.merge(action.getTarget(), 1, Integer::sum));

        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }

    private Optional<Player> dayVoteTarget(List<DayVote> votes) {
        Map<Player, Integer> counts = new HashMap<>();
        votes.forEach(vote -> counts.merge(vote.getTarget(), 1, Integer::sum));
        if (counts.isEmpty()) {
            return Optional.empty();
        }
        int max = counts.values().stream().max(Comparator.naturalOrder()).orElse(0);
        long tied = counts.values().stream().filter(count -> count == max).count();
        if (tied > 1) {
            return Optional.empty();
        }
        return counts.entrySet().stream()
                .filter(entry -> entry.getValue() == max)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private void applySettings(Room room, int mafiaCount, int doctorCount, int jesterCount, int dayVoteSeconds) {
        if (mafiaCount < 1) {
            throw new BadRequestException("At least one mafia is required");
        }
        room.setMafiaCount(mafiaCount);
        room.setDoctorCount(doctorCount);
        room.setJesterCount(jesterCount);
        room.setDayVoteSeconds(dayVoteSeconds);
    }

    private void addRoles(List<RoleType> roles, RoleType role, int count) {
        for (int i = 0; i < count; i++) {
            roles.add(role);
        }
    }

    private Room room(String code) {
        return roomRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Room not found"));
    }

    private User currentUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new NotFoundException("Current user not found"));
    }

    private Player currentPlayer(Room room, UserPrincipal principal) {
        return playerRepository.findByRoomAndUser(room, currentUser(principal))
                .orElseThrow(() -> new ForbiddenException("You are not in this room"));
    }

    private Player playerInRoom(Room room, Long playerId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found"));
        if (!player.getRoom().getId().equals(room.getId())) {
            throw new NotFoundException("Player not found in this room");
        }
        return player;
    }

    private void assertHost(Room room, UserPrincipal principal) {
        if (!room.getHost().getId().equals(principal.getId())) {
            throw new ForbiddenException("Only the host can perform this action");
        }
    }

    private void assertLobby(Room room) {
        if (room.getStatus() != RoomStatus.LOBBY) {
            throw new BadRequestException("Room is no longer in lobby");
        }
    }

    private void assertPhase(Room room, GamePhase phase) {
        if (room.getPhase() != phase || room.getStatus() != RoomStatus.IN_PROGRESS) {
            throw new BadRequestException("Room is not in " + phase + " phase");
        }
    }

    private void assertAlive(Player player) {
        if (!player.isAlive()) {
            throw new ForbiddenException("Dead players cannot perform this action");
        }
    }

    private String generateCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                builder.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            code = builder.toString();
        } while (roomRepository.existsByCode(code));
        return code;
    }
}
