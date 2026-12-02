package com.example.meeting_scheduler.controller;

import com.example.meeting_scheduler.dto.ParticipantSummary;
import com.example.meeting_scheduler.model.Role;
import com.example.meeting_scheduler.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/participants")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ParticipantSummary>> getAllParticipants() {
        List<ParticipantSummary> participants = userRepository.findByRole(Role.PARTICIPANT).stream()
                .map(u -> new ParticipantSummary(u.getId(), u.getName(), u.getEmail()))
                .toList();
        return ResponseEntity.ok(participants);
    }
}
