package com.example.meeting_scheduler.controller;

import com.example.meeting_scheduler.dto.AssignParticipantsRequest;
import com.example.meeting_scheduler.dto.CreateMeetingRequest;
import com.example.meeting_scheduler.dto.MeetingResponse;
import com.example.meeting_scheduler.service.MeetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<MeetingResponse> createMeeting(
            @Valid @RequestBody CreateMeetingRequest request,
            Authentication authentication) {
        MeetingResponse created = meetingService.createMeeting(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/participants")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<MeetingResponse> assignParticipants(
            @PathVariable String id,
            @Valid @RequestBody AssignParticipantsRequest request) {
        return ResponseEntity.ok(meetingService.assignParticipants(id, request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<MeetingResponse>> getAllMeetings() {
        return ResponseEntity.ok(meetingService.getAllMeetings());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('PARTICIPANT')")
    public ResponseEntity<List<MeetingResponse>> getMyMeetings(Authentication authentication) {
        return ResponseEntity.ok(meetingService.getMyMeetings(authentication.getName()));
    }
}
