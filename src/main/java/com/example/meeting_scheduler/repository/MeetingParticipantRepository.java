package com.example.meeting_scheduler.repository;

import com.example.meeting_scheduler.model.MeetingParticipant;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;

public interface MeetingParticipantRepository extends MongoRepository<MeetingParticipant, String> {
    boolean existsByMeetingIdAndParticipantId(String meetingId, String participantId);
    List<MeetingParticipant> findByParticipantIdAndMeetingDate(String participantId, LocalDate meetingDate);
    List<MeetingParticipant> findByParticipantId(String participantId);
    List<MeetingParticipant> findByMeetingId(String meetingId);
}
