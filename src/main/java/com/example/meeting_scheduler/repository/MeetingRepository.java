package com.example.meeting_scheduler.repository;

import com.example.meeting_scheduler.model.Meeting;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MeetingRepository extends MongoRepository<Meeting, String> {
    List<Meeting> findAllByOrderByMeetingDateAscStartTimeAsc();
    List<Meeting> findByIdInOrderByMeetingDateAscStartTimeAsc(List<String> ids);
}
