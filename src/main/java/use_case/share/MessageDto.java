package use_case.share;

import java.time.Instant;

/**
 * A conversation message, for the outer layers.
 *
 * @param role      who wrote it (for example the user or the assistant)
 * @param content   the message text
 * @param timeStamp when it was written, in epoch milliseconds
 */
public record MessageDto(String role, String content, Instant timeStamp) {

}
