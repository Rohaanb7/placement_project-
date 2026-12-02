package com.example.meeting_scheduler.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Document(collection = "meeting_participants")
@CompoundIndex(name = "meeting_participant_unique_idx", def = "{'meetingId': 1, 'participantId': 1}", unique = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingParticipant {

    @Id
    private String id;

    @Indexed
    private String meetingId;

    private String meetingTitle;

    @Indexed
    private String participantId;

    private LocalDate meetingDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private LocalDateTime assignedAt;
}
