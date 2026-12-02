package com.example.meeting_scheduler.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "meetings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Meeting {

    @Id
    private String id;

    private String title;

    private String description;

    private LocalDate meetingDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private String organizerId;

    private String organizerName;

    @Builder.Default
    private List<String> participantIds = new ArrayList<>();
}
