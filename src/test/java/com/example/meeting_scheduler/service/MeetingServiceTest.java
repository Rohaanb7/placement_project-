package com.example.meeting_scheduler.service;

import com.example.meeting_scheduler.dto.AssignParticipantsRequest;
import com.example.meeting_scheduler.dto.CreateMeetingRequest;
import com.example.meeting_scheduler.dto.MeetingResponse;
import com.example.meeting_scheduler.exception.SchedulingConflictException;
import com.example.meeting_scheduler.model.Meeting;
import com.example.meeting_scheduler.model.MeetingParticipant;
import com.example.meeting_scheduler.model.Role;
import com.example.meeting_scheduler.model.User;
import com.example.meeting_scheduler.repository.MeetingParticipantRepository;
import com.example.meeting_scheduler.repository.MeetingRepository;
import com.example.meeting_scheduler.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock
    private MeetingRepository meetingRepository;

    @Mock
    private MeetingParticipantRepository meetingParticipantRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private MeetingService meetingService;

    @Test
    void createMeeting_rejectsInvalidTimeRange() {
        CreateMeetingRequest request = new CreateMeetingRequest(
                "Standup",
                "Daily sync",
                LocalDate.of(2026, 12, 10),
                LocalTime.of(10, 0),
                LocalTime.of(9, 30),
                null
        );

        assertThrows(IllegalArgumentException.class,
                () -> meetingService.createMeeting(request, "org@example.com"));
        verifyNoInteractions(meetingRepository);
    }

    @Test
    void assignParticipants_rejectsOverlappingMeeting() {
        User participant = User.builder().id("u2").name("Alice").email("alice@example.com").role(Role.PARTICIPANT).build();

        Meeting targetMeeting = Meeting.builder()
                .id("m10")
                .title("Design Review")
                .meetingDate(LocalDate.of(2026, 12, 10))
                .startTime(LocalTime.of(10, 30))
                .endTime(LocalTime.of(11, 30))
                .organizerId("u1")
                .organizerName("Org")
                .participantIds(new ArrayList<>())
                .build();

        MeetingParticipant existingAssignment = MeetingParticipant.builder()
                .id("mp1")
                .meetingId("m9")
                .meetingTitle("Sprint Planning")
                .participantId("u2")
                .meetingDate(LocalDate.of(2026, 12, 10))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .build();

        when(meetingRepository.findById("m10")).thenReturn(Optional.of(targetMeeting));
        when(userRepository.findById("u2")).thenReturn(Optional.of(participant));
        when(meetingParticipantRepository.existsByMeetingIdAndParticipantId("m10", "u2")).thenReturn(false);
        when(meetingParticipantRepository.findByParticipantIdAndMeetingDate("u2", LocalDate.of(2026, 12, 10)))
                .thenReturn(List.of(existingAssignment));

        SchedulingConflictException ex = assertThrows(
                SchedulingConflictException.class,
                () -> meetingService.assignParticipants("m10", new AssignParticipantsRequest(List.of("u2")))
        );

        assertTrue(ex.getMessage().contains("Alice"));
        assertTrue(ex.getMessage().contains("Sprint Planning"));
        verify(meetingParticipantRepository, never()).saveAll(anyList());
    }

    @Test
    void assignParticipants_savesWhenNoConflict() {
        User participant = User.builder().id("u2").name("Alice").email("alice@example.com").role(Role.PARTICIPANT).build();

        Meeting targetMeeting = Meeting.builder()
                .id("m10")
                .title("Design Review")
                .meetingDate(LocalDate.of(2026, 12, 10))
                .startTime(LocalTime.of(11, 0))
                .endTime(LocalTime.of(12, 0))
                .organizerId("u1")
                .organizerName("Org")
                .participantIds(new ArrayList<>())
                .build();

        MeetingParticipant backToBackAssignment = MeetingParticipant.builder()
                .id("mp1")
                .meetingId("m9")
                .meetingTitle("Sprint Planning")
                .participantId("u2")
                .meetingDate(LocalDate.of(2026, 12, 10))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .build();

        when(meetingRepository.findById("m10")).thenReturn(Optional.of(targetMeeting));
        when(userRepository.findById("u2")).thenReturn(Optional.of(participant));
        when(meetingParticipantRepository.existsByMeetingIdAndParticipantId("m10", "u2")).thenReturn(false);
        when(meetingParticipantRepository.findByParticipantIdAndMeetingDate("u2", LocalDate.of(2026, 12, 10)))
                .thenReturn(List.of(backToBackAssignment));
        when(meetingRepository.save(any(Meeting.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findAllById(any())).thenReturn(List.of(participant));

        MeetingResponse response = meetingService.assignParticipants("m10", new AssignParticipantsRequest(List.of("u2")));

        assertEquals(1, response.participants().size());
        assertEquals("Alice", response.participants().get(0).name());
        verify(meetingParticipantRepository, times(1)).saveAll(anyList());
    }

    @Test
    void assignParticipants_rejectsNonParticipantRole() {
        User organizer = User.builder().id("u1").name("Org").email("org@example.com").role(Role.ORGANIZER).build();
        Meeting targetMeeting = Meeting.builder()
                .id("m10")
                .title("Design Review")
                .meetingDate(LocalDate.of(2026, 12, 10))
                .startTime(LocalTime.of(11, 0))
                .endTime(LocalTime.of(12, 0))
                .organizerId("u1")
                .organizerName("Org")
                .participantIds(new ArrayList<>())
                .build();

        when(meetingRepository.findById("m10")).thenReturn(Optional.of(targetMeeting));
        when(userRepository.findById("u1")).thenReturn(Optional.of(organizer));

        assertThrows(IllegalArgumentException.class,
                () -> meetingService.assignParticipants("m10", new AssignParticipantsRequest(List.of("u1"))));
        verify(meetingParticipantRepository, never()).saveAll(anyList());
    }
}
