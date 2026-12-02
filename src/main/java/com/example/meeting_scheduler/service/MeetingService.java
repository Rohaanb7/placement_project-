package com.example.meeting_scheduler.service;

import com.example.meeting_scheduler.dto.AssignParticipantsRequest;
import com.example.meeting_scheduler.dto.CreateMeetingRequest;
import com.example.meeting_scheduler.dto.MeetingResponse;
import com.example.meeting_scheduler.dto.ParticipantSummary;
import com.example.meeting_scheduler.exception.ResourceNotFoundException;
import com.example.meeting_scheduler.exception.SchedulingConflictException;
import com.example.meeting_scheduler.model.Meeting;
import com.example.meeting_scheduler.model.MeetingParticipant;
import com.example.meeting_scheduler.model.Role;
import com.example.meeting_scheduler.model.User;
import com.example.meeting_scheduler.repository.MeetingParticipantRepository;
import com.example.meeting_scheduler.repository.MeetingRepository;
import com.example.meeting_scheduler.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final UserRepository userRepository;

    public MeetingResponse createMeeting(CreateMeetingRequest request, String organizerEmail) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        User organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        List<User> validatedParticipants = validateParticipantsAndConflicts(
                null,
                request.participantIds(),
                request.meetingDate(),
                request.startTime(),
                request.endTime()
        );

        List<String> participantIds = validatedParticipants.stream()
                .map(User::getId)
                .toList();

        Meeting meeting = Meeting.builder()
                .title(request.title().trim())
                .description(request.description() == null ? null : request.description().trim())
                .meetingDate(request.meetingDate())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .organizerId(organizer.getId())
                .organizerName(organizer.getName())
                .participantIds(new ArrayList<>(participantIds))
                .build();

        Meeting saved = meetingRepository.save(meeting);
        saveParticipantAssignments(saved, validatedParticipants);

        return toResponse(saved);
    }

    public MeetingResponse assignParticipants(String meetingId, AssignParticipantsRequest request) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + meetingId));

        List<User> participantsToAdd = validateParticipantsAndConflicts(
                meeting.getId(),
                request.participantIds(),
                meeting.getMeetingDate(),
                meeting.getStartTime(),
                meeting.getEndTime()
        );

        if (!participantsToAdd.isEmpty()) {
            saveParticipantAssignments(meeting, participantsToAdd);
            Set<String> updatedIds = new LinkedHashSet<>(meeting.getParticipantIds());
            participantsToAdd.forEach(u -> updatedIds.add(u.getId()));
            meeting.setParticipantIds(new ArrayList<>(updatedIds));
            meeting = meetingRepository.save(meeting);
        }

        return toResponse(meeting);
    }

    public List<MeetingResponse> getAllMeetings() {
        List<Meeting> meetings = meetingRepository.findAllByOrderByMeetingDateAscStartTimeAsc();
        return toResponses(meetings);
    }

    public List<MeetingResponse> getMyMeetings(String participantEmail) {
        User participant = userRepository.findByEmail(participantEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found"));

        List<String> meetingIds = meetingParticipantRepository.findByParticipantId(participant.getId()).stream()
                .map(MeetingParticipant::getMeetingId)
                .distinct()
                .toList();

        if (meetingIds.isEmpty()) {
            return List.of();
        }

        List<Meeting> meetings = meetingRepository.findByIdInOrderByMeetingDateAscStartTimeAsc(meetingIds);
        return toResponses(meetings);
    }

    private List<User> validateParticipantsAndConflicts(
            String existingMeetingId,
            List<String> requestedIds,
            LocalDate meetingDate,
            LocalTime startTime,
            LocalTime endTime) {

        if (requestedIds == null || requestedIds.isEmpty()) {
            return List.of();
        }

        Set<String> uniqueIds = new LinkedHashSet<>(requestedIds);
        List<User> participantsToAdd = new ArrayList<>();

        for (String participantId : uniqueIds) {
            User participant = userRepository.findById(participantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Participant not found with id: " + participantId));

            if (participant.getRole() != Role.PARTICIPANT) {
                throw new IllegalArgumentException(
                        "User " + participant.getName() + " does not have the PARTICIPANT role");
            }

            if (existingMeetingId != null
                    && meetingParticipantRepository.existsByMeetingIdAndParticipantId(existingMeetingId, participantId)) {
                continue;
            }

            List<MeetingParticipant> sameDayAssignments =
                    meetingParticipantRepository.findByParticipantIdAndMeetingDate(participantId, meetingDate);

            for (MeetingParticipant existing : sameDayAssignments) {
                if (existing.getStartTime().isBefore(endTime) && existing.getEndTime().isAfter(startTime)) {
                    throw new SchedulingConflictException(String.format(
                            "Scheduling conflict for %s (%s): already assigned to '%s' on %s from %s to %s",
                            participant.getName(),
                            participant.getEmail(),
                            existing.getMeetingTitle(),
                            existing.getMeetingDate(),
                            existing.getStartTime(),
                            existing.getEndTime()
                    ));
                }
            }

            participantsToAdd.add(participant);
        }

        return participantsToAdd;
    }

    private void saveParticipantAssignments(Meeting meeting, List<User> participants) {
        if (participants.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<MeetingParticipant> assignments = participants.stream()
                .map(participant -> MeetingParticipant.builder()
                        .meetingId(meeting.getId())
                        .meetingTitle(meeting.getTitle())
                        .participantId(participant.getId())
                        .meetingDate(meeting.getMeetingDate())
                        .startTime(meeting.getStartTime())
                        .endTime(meeting.getEndTime())
                        .assignedAt(now)
                        .build())
                .toList();
        meetingParticipantRepository.saveAll(assignments);
    }

    private MeetingResponse toResponse(Meeting meeting) {
        return toResponses(List.of(meeting)).get(0);
    }

    private List<MeetingResponse> toResponses(List<Meeting> meetings) {
        Set<String> allParticipantIds = meetings.stream()
                .flatMap(m -> m.getParticipantIds().stream())
                .collect(Collectors.toSet());

        Map<String, User> usersById = allParticipantIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(allParticipantIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return meetings.stream()
                .map(meeting -> {
                    List<ParticipantSummary> participants = meeting.getParticipantIds().stream()
                            .map(usersById::get)
                            .filter(u -> u != null)
                            .map(u -> new ParticipantSummary(u.getId(), u.getName(), u.getEmail()))
                            .toList();
                    return new MeetingResponse(
                            meeting.getId(),
                            meeting.getTitle(),
                            meeting.getDescription(),
                            meeting.getMeetingDate(),
                            meeting.getStartTime(),
                            meeting.getEndTime(),
                            meeting.getOrganizerId(),
                            meeting.getOrganizerName(),
                            participants
                    );
                })
                .toList();
    }
}
