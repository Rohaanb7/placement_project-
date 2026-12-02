package com.example.meeting_scheduler.dto;

import com.example.meeting_scheduler.model.Role;

public record AuthResponse(
        String token,
        String id,
        String name,
        String email,
        Role role
) {}
