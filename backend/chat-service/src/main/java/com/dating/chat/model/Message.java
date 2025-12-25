package com.dating.chat.model;

import com.dating.chat.dto.websocket.MessageType;
import com.dating.common.constant.MessageStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Message entity - represents a chat message between matched users.
 * Maps to the 'messages' table in the database.
 *
 * <p><b>Design:</b> Uses MessageStatus enum for delivery tracking (SENT → DELIVERED → READ).</p>
 * <p><b>Performance:</b> Denormalizes sender_name to avoid extra joins in chat queries.</p>
 * <p><b>Data Integrity:</b> Composite indexes for fast message retrieval by match and status.</p>
 */
@Entity
@Table(name = "messages", indexes = {
        @Index(name = "idx_messages_match_id", columnList = "match_id"),
        @Index(name = "idx_messages_sender", columnList = "sender_id"),
        @Index(name = "idx_messages_status", columnList = "status"),
        @Index(name = "idx_messages_created", columnList = "created_at"),
        @Index(name = "idx_messages_match_created", columnList = "match_id, created_at"),
        @Index(name = "idx_messages_match_status", columnList = "match_id, sender_id, status")
})
@Getter
@Setter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA requirement
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // For builder only
@Builder
@EqualsAndHashCode(of = "id")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Match ID (also serves as conversation ID).
     */
    @Column(name = "match_id", nullable = false)
    @NotNull(message = "Match ID is required")
    private UUID matchId;

    /**
     * ID of the user who sent the message.
     */
    @Column(name = "sender_id", nullable = false)
    @NotNull(message = "Sender ID is required")
    private UUID senderId;

    /**
     * Message content.
     * Validated for non-blank and max length to prevent abuse.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    @NotBlank(message = "Message content cannot be blank")
    @Size(max = 10000, message = "Message content must not exceed 10000 characters")
    private String content;

    /**
     * Message type (TEXT, IMAGE, FILE, etc.).
     * Uses enum for type safety.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 20)
    @NotNull(message = "Message type is required")
    @Builder.Default
    private MessageType type = MessageType.TEXT;

    /**
     * Sender name (denormalized for performance).
     * Avoids extra join to users table when rendering chat.
     */
    @Column(name = "sender_name", length = 100)
    @Size(max = 100, message = "Sender name must not exceed 100 characters")
    private String senderName;

    /**
     * Message delivery status (SENT, DELIVERED, READ).
     * Uses enum for state machine transitions.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @NotNull(message = "Message status is required")
    @Builder.Default
    private MessageStatus status = MessageStatus.SENT;

    /**
     * When the message was created/sent.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * When the message was delivered to receiver's device.
     */
    @Column(name = "delivered_at")
    private Instant deliveredAt;

    /**
     * When the message was read by the receiver.
     */
    @Column(name = "read_at")
    private Instant readAt;

    /**
     * Soft delete timestamp (null = not deleted).
     */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * Mark message as delivered.
     * Follows state machine: SENT → DELIVERED.
     */
    public void markAsDelivered() {
        if (this.status == MessageStatus.SENT) {
            this.status = MessageStatus.DELIVERED;
            this.deliveredAt = Instant.now();
        }
    }

    /**
     * Mark message as read.
     * Follows state machine: SENT/DELIVERED → READ.
     * Auto-sets deliveredAt if not already set.
     */
    public void markAsRead() {
        if (this.status != MessageStatus.READ) {
            this.status = MessageStatus.READ;
            this.readAt = Instant.now();
            if (this.deliveredAt == null) {
                this.deliveredAt = Instant.now();
            }
        }
    }

    /**
     * Soft delete this message.
     */
    public void softDelete() {
        if (this.deletedAt == null) {
            this.deletedAt = Instant.now();
        }
    }

    /**
     * Check if message is deleted.
     *
     * @return true if soft deleted
     */
    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    /**
     * Check if message has been delivered.
     *
     * @return true if status is DELIVERED or READ
     */
    public boolean isDelivered() {
        return status != null && status.isDelivered();
    }

    /**
     * Check if message has been read.
     *
     * @return true if status is READ
     */
    public boolean isRead() {
        return status != null && status.isRead();
    }
}
