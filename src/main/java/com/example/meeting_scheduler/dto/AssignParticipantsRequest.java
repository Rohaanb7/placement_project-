package com.example.meeting_scheduler.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AssignParticipantsRequest(
        @NotEmpty(message = "At least one participant ID is required")
        List<String> participantIds
) {}
