package com.example.meeting_scheduler.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record MeetingResponse(
        String id,
        String title,
        String description,
        LocalDate meetingDate,
        LocalTime startTime,
        LocalTime endTime,
        String organizerId,
        String organizerName,
        List<ParticipantSummary> participants
) {}
