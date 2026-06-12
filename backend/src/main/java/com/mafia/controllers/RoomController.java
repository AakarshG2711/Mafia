package com.mafia.controllers;

import com.mafia.dtos.CreateRoomRequest;
import com.mafia.dtos.JoinRoomRequest;
import com.mafia.dtos.NightActionRequest;
import com.mafia.dtos.RoomSettingsRequest;
import com.mafia.dtos.RoomStateDto;
import com.mafia.dtos.VoteRequest;
import com.mafia.security.UserPrincipal;
import com.mafia.services.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {
    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomStateDto create(@Valid @RequestBody CreateRoomRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        return roomService.create(request, principal);
    }

    @PostMapping("/join")
    public RoomStateDto join(@Valid @RequestBody JoinRoomRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        return roomService.join(request, principal);
    }

    @GetMapping("/{code}")
    public RoomStateDto state(@PathVariable String code, @AuthenticationPrincipal UserPrincipal principal) {
        return roomService.state(code, principal);
    }

    @PutMapping("/{code}/settings")
    public RoomStateDto updateSettings(
            @PathVariable String code,
            @Valid @RequestBody RoomSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return roomService.updateSettings(code, request, principal);
    }

    @DeleteMapping("/{code}/players/{playerId}")
    public RoomStateDto kick(
            @PathVariable String code,
            @PathVariable Long playerId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return roomService.kick(code, playerId, principal);
    }

    @PostMapping("/{code}/start")
    public RoomStateDto start(@PathVariable String code, @AuthenticationPrincipal UserPrincipal principal) {
        return roomService.start(code, principal);
    }

    @PostMapping("/{code}/night-action")
    public RoomStateDto nightAction(
            @PathVariable String code,
            @Valid @RequestBody NightActionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return roomService.nightAction(code, request, principal);
    }

    @PostMapping("/{code}/vote")
    public RoomStateDto vote(
            @PathVariable String code,
            @Valid @RequestBody VoteRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return roomService.vote(code, request, principal);
    }

    @PostMapping("/{code}/advance")
    public RoomStateDto advance(@PathVariable String code, @AuthenticationPrincipal UserPrincipal principal) {
        return roomService.advance(code, principal);
    }
}

