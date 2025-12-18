package com.dating.chat.controller;

import com.dating.chat.dto.websocket.ChatMessageEvent;
import com.dating.chat.dto.websocket.MarkReadRequest;
import com.dating.chat.dto.websocket.MessageType;
import com.dating.chat.dto.websocket.SendMessageRequest;
import com.dating.chat.dto.websocket.TypingIndicator;
import com.dating.chat.security.StompPrincipal;
import com.dating.chat.service.ChatMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class ChatWebSocketControllerTest {

    private static final String TEST_USER = "testuser";
    private static final String HELLO_MSG = "Hello!";
    private static final String QUEUE_MESSAGES = "/queue/messages";
    private static final String QUEUE_DELIVERED = "/queue/delivered";
    private static final String QUEUE_TYPING = "/queue/typing";
    private static final String QUEUE_READ = "/queue/read";

    @Mock
    private ChatMessageService chatMessageService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private com.dating.chat.service.PresenceService presenceService;

    @Mock
    private com.dating.chat.service.PushNotificationService pushNotificationService;

    @InjectMocks
    private ChatWebSocketController controller;

    private UUID userId;
    private UUID otherUserId;
    private UUID matchId;
    private StompPrincipal principal;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        userId = UUID.randomUUID();
        otherUserId = UUID.randomUUID();
        matchId = UUID.randomUUID();
        principal = new StompPrincipal(userId.toString(), TEST_USER);
    }

    @Test
    @SuppressWarnings("null")
    void sendMessageShouldSaveAndBroadcastMessage() {
        SendMessageRequest request = new SendMessageRequest(matchId, HELLO_MSG, MessageType.TEXT, null, null);

        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
        when(chatMessageService.saveMessage(any(), any(), any(), any(), any()))
                .thenReturn(new ChatMessageEvent(
                        UUID.randomUUID(),
                        matchId,
                        userId,
                        TEST_USER,
                        HELLO_MSG,
                        MessageType.TEXT,
                        Instant.now()));
        when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(otherUserId);

        controller.sendMessage(request, principal);

        verify(chatMessageService).saveMessage(matchId, userId, TEST_USER, HELLO_MSG,
                MessageType.TEXT);
        verify(messagingTemplate).convertAndSendToUser(eq(otherUserId.toString()), eq(QUEUE_MESSAGES), any());
        verify(messagingTemplate).convertAndSendToUser(eq(userId.toString()), eq(QUEUE_DELIVERED),
                any(Object.class));
    }

    @Test
    void sendMessageShouldThrowExceptionWhenNotAuthorized() {
        SendMessageRequest request = new SendMessageRequest(matchId, HELLO_MSG, MessageType.TEXT, null, null);
        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(false);

        assertThatThrownBy(() -> controller.sendMessage(request, principal))
                .isInstanceOf(AccessDeniedException.class);

        verify(chatMessageService, never()).saveMessage(any(), any(), any(), any(), any());
    }

    @Test
    void sendMessageShouldThrowExceptionWhenPrincipalIsNull() {
        SendMessageRequest request = new SendMessageRequest(matchId, HELLO_MSG, MessageType.TEXT, null, null);

        assertThatThrownBy(() -> controller.sendMessage(request, null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Authentication required");
    }

    @Test
    void typingShouldBroadcastTypingIndicator() {
        TypingIndicator indicator = new TypingIndicator(matchId, true);

        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
        when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(otherUserId);

        controller.typing(indicator, principal);
        @SuppressWarnings("null")
        String otherUserIdStr = otherUserId.toString();
        verify(messagingTemplate).convertAndSendToUser(eq(otherUserIdStr), eq(QUEUE_TYPING), any());
    }

    @Test
    void typingShouldSilentlyIgnoreWhenNotAuthorized() {
        TypingIndicator indicator = new TypingIndicator(matchId, true);
        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(false);

        controller.typing(indicator, principal);

        verify(messagingTemplate, never()).convertAndSendToUser(anyString(), anyString(), any());
    }

    @Test
    void markReadShouldUpdateAndNotify() {
        UUID lastReadMessageId = UUID.randomUUID();
        MarkReadRequest request = new MarkReadRequest(matchId, lastReadMessageId);

        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
        when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(otherUserId);

        controller.markRead(request, principal);

        verify(chatMessageService).markMessagesAsRead(matchId, userId, lastReadMessageId);
        @SuppressWarnings("null")
        String otherUserIdStr = otherUserId.toString();
        verify(messagingTemplate).convertAndSendToUser(eq(otherUserIdStr), eq(QUEUE_READ), any());
    }

    @Test
    void markReadShouldThrowExceptionWhenNotAuthorized() {
        UUID lastReadMessageId = UUID.randomUUID();
        MarkReadRequest request = new MarkReadRequest(matchId, lastReadMessageId);
        when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(false);

        assertThatThrownBy(() -> controller.markRead(request, principal))
                .isInstanceOf(AccessDeniedException.class);

        verify(chatMessageService, never()).markMessagesAsRead(any(), any(), any());
    }
}
