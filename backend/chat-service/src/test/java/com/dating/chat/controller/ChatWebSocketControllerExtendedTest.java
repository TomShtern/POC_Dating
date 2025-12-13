package com.dating.chat.controller;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.dating.chat.dto.websocket.ChatMessageEvent;
import com.dating.chat.dto.websocket.MessageType;
import com.dating.chat.dto.websocket.SendMessageRequest;
import com.dating.chat.security.StompPrincipal;
import com.dating.chat.service.ChatMessageService;
import com.dating.chat.service.IdempotencyService;
import com.dating.chat.service.PresenceService;
import com.dating.chat.service.PushNotificationService;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class ChatWebSocketControllerExtendedTest {

        private static final String DEFAULT_USER_NAME = "John";
        private static final String DEFAULT_MESSAGE_CONTENT = "Hello";
        private static final String IDEMPOTENCY_KEY = "idempotency-key-123";

        @Mock
        private ChatMessageService chatMessageService;

        @Mock
        private SimpMessagingTemplate messagingTemplate;

        @Mock
        private IdempotencyService idempotencyService;

        @Mock
        private PresenceService presenceService;

        @Mock
        private PushNotificationService pushNotificationService;

        private ChatWebSocketController controller;

        @BeforeEach
        @SuppressWarnings("unused")
        void setUp() {
                controller = new ChatWebSocketController(
                                chatMessageService,
                                messagingTemplate,
                                idempotencyService,
                                presenceService,
                                pushNotificationService);
        }

        @Test
        void sendMessageWithIdempotencyKeyChecksDuplicates() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                UUID recipientId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, IDEMPOTENCY_KEY, null);

                when(idempotencyService.checkAndSet(userId.toString(), IDEMPOTENCY_KEY)).thenReturn(true);
                when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
                when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(recipientId);
                when(chatMessageService.saveMessage(eq(matchId), eq(userId), eq(DEFAULT_USER_NAME),
                                eq(DEFAULT_MESSAGE_CONTENT), eq(MessageType.TEXT)))
                                .thenReturn(createTestMessageEvent(matchId, userId));
                when(presenceService.isOnline(recipientId.toString())).thenReturn(true);

                controller.sendMessage(request, principal);

                verify(idempotencyService).checkAndSet(userId.toString(), IDEMPOTENCY_KEY);
                verify(chatMessageService).saveMessage(eq(matchId), eq(userId), eq(DEFAULT_USER_NAME),
                                eq(DEFAULT_MESSAGE_CONTENT), eq(MessageType.TEXT));
        }

        @Test
        void sendMessageDuplicateIdempotencyKeyIgnoresMessage() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, "duplicate-key", null);

                when(idempotencyService.checkAndSet(userId.toString(), "duplicate-key")).thenReturn(false);

                controller.sendMessage(request, principal);

                verify(chatMessageService, never()).saveMessage(any(), any(), any(), any(), any());
                verify(messagingTemplate, never()).convertAndSendToUser(anyString(), anyString(), any());
        }

        @Test
        void sendMessageRecipientOnlineMarksAsDelivered() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                UUID recipientId = UUID.randomUUID();
                UUID messageId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, null, null);

                ChatMessageEvent savedMessage = new ChatMessageEvent(
                                messageId, matchId, userId, DEFAULT_USER_NAME, DEFAULT_MESSAGE_CONTENT,
                                MessageType.TEXT, Instant.now());

                when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
                when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(recipientId);
                when(chatMessageService.saveMessage(any(), any(), any(), any(), any())).thenReturn(savedMessage);
                when(presenceService.isOnline(recipientId.toString())).thenReturn(true);

                controller.sendMessage(request, principal);

                verify(chatMessageService).markMessageAsDelivered(messageId);
                verify(pushNotificationService, never()).sendMessageNotification(any(), any());
        }

        @Test
        void sendMessageRecipientOfflineSendsPushNotification() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                UUID recipientId = UUID.randomUUID();
                UUID messageId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, null, null);

                ChatMessageEvent savedMessage = new ChatMessageEvent(
                                messageId, matchId, userId, DEFAULT_USER_NAME, DEFAULT_MESSAGE_CONTENT,
                                MessageType.TEXT, Instant.now());

                when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
                when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(recipientId);
                when(chatMessageService.saveMessage(any(), any(), any(), any(), any())).thenReturn(savedMessage);
                when(presenceService.isOnline(recipientId.toString())).thenReturn(false);

                controller.sendMessage(request, principal);

                verify(chatMessageService, never()).markMessageAsDelivered(any());
                verify(pushNotificationService).sendMessageNotification(recipientId, savedMessage);
        }

        @Test
        void sendMessageWithoutIdempotencyKeySkipsCheck() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                UUID recipientId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, null, null);

                when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
                when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(recipientId);
                when(chatMessageService.saveMessage(any(), any(), any(), any(), any()))
                                .thenReturn(createTestMessageEvent(matchId, userId));
                when(presenceService.isOnline(recipientId.toString())).thenReturn(true);

                controller.sendMessage(request, principal);

                verify(idempotencyService, never()).checkAndSet(anyString(), anyString());
        }

        @Test
        void sendMessageWithEmptyIdempotencyKeySkipsCheck() {
                UUID userId = UUID.randomUUID();
                UUID matchId = UUID.randomUUID();
                UUID recipientId = UUID.randomUUID();
                StompPrincipal principal = new StompPrincipal(userId.toString(), DEFAULT_USER_NAME);

                SendMessageRequest request = new SendMessageRequest(
                                matchId, DEFAULT_MESSAGE_CONTENT, MessageType.TEXT, "", null);

                when(chatMessageService.isUserInMatch(userId, matchId)).thenReturn(true);
                when(chatMessageService.getOtherUserId(matchId, userId)).thenReturn(recipientId);
                when(chatMessageService.saveMessage(any(), any(), any(), any(), any()))
                                .thenReturn(createTestMessageEvent(matchId, userId));
                when(presenceService.isOnline(recipientId.toString())).thenReturn(true);

                controller.sendMessage(request, principal);

                verify(idempotencyService, never()).checkAndSet(anyString(), anyString());
        }

        private ChatMessageEvent createTestMessageEvent(UUID matchId, UUID senderId) {
                return new ChatMessageEvent(
                                UUID.randomUUID(),
                                matchId,
                                senderId,
                                DEFAULT_USER_NAME,
                                DEFAULT_MESSAGE_CONTENT,
                                MessageType.TEXT,
                                Instant.now());
        }
}
