package com.example.meeting_scheduler.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record CreateMeetingRequest(
        @NotBlank(message = "Meeting title is required")
        String title,

        String description,

        @NotNull(message = "Meeting date is required")
        LocalDate meetingDate,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "End time is required")
        LocalTime endTime,

        List<String> participantIds
) {}
