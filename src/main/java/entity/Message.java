package entity;

import java.time.Instant;

public record Message(Role role, String content, Instant timestamp) {

    public enum Role {
        USER, ASSISTANT
    }; // matches the API's role names

    public Message {
        if (role == null) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        if (content == null || content.isBlank() || timestamp == null) {
            throw new IllegalArgumentException("content and timestamp cannot be null");
        }
    }
}
