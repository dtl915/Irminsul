package entity;

import java.time.Instant;

public record Message(Role role, String content, Instant timestamp) {

    public enum Role {
        /** Who wrote a message: the user or the assistant. */
        USER, ASSISTANT
    }; // matches the API's role names

    /** Checks that every component is present and the content isn't blank. */
    public Message {
        if (role == null) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        if (content == null || content.isBlank() || timestamp == null) {
            throw new IllegalArgumentException("content and timestamp cannot be null");
        }
    }
}
