package com.example.expressionservice.notification;

import java.time.Instant;
import java.util.List;

public record NotificationEvent(
        String eventId,
        String sourceService,
        String eventType,
        Instant occurredAt,
        List<String> recipientIds,
        PostCommentedPayload payload
) {

    public record PostCommentedPayload(
            Long publicationId,
            Long commentId,
            Integer commenterId
    ) {
    }
}
