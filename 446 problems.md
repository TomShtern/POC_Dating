# IDE Warnings – Comprehensive List

This document records **all** IDE warnings reported for the `POC_Dating` backend project. Each warning includes the file path (relative to the project root), line number(s), and the warning message.

---

## `backend/api-gateway/src/main/java/com/dating/gateway/exception/GatewayExceptionHandler.java`
- **Line 73**: Null type safety – The expression of type `Mono<DataBuffer>` needs unchecked conversion to conform to `@NonNull Publisher<? extends DataBuffer>`.
- **Line 73**: Null type safety – The expression of type `byte[]` needs unchecked conversion to conform to `@NonNull byte[]`.

---

## `backend/api-gateway/src/main/java/com/dating/gateway/filter/JwtAuthenticationFilter.java`
- **Line 45**: Illegal redefinition of parameter `exchange` (inherited method from `GlobalFilter` does not constrain this parameter).
- **Line 45**: Illegal redefinition of parameter `chain` (inherited method from `GlobalFilter` does not constrain this parameter).
- **Line 52**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 60**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 69**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 75**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 87**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 108**: Null type safety – The expression of type `Mono<DataBuffer>` needs unchecked conversion to conform to `@NonNull Publisher<? extends DataBuffer>`.
- **Line 108**: Null type safety – The expression of type `byte[]` needs unchecked conversion to conform to `@NonNull byte[]`.

---

## `backend/api-gateway/src/main/java/com/dating/gateway/filter/RateLimitFilter.java`
- **Line 38**: Illegal redefinition of parameter `exchange` (inherited method from `GlobalFilter` does not constrain this parameter).
- **Line 38**: Illegal redefinition of parameter `chain` (inherited method from `GlobalFilter` does not constrain this parameter).
- **Lines 56‑64**: Null type safety – The expression of type `Mono<Void>` needs unchecked conversion to conform to `@NonNull Mono<Void>`.
- **Line 76**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.
- **Line 114**: Null type safety – The expression of type `Mono<DataBuffer>` needs unchecked conversion to conform to `@NonNull Publisher<? extends DataBuffer>`.
- **Line 114**: Null type safety – The expression of type `byte[]` needs unchecked conversion to conform to `@NonNull byte[]`.

---

## `backend/chat-service/src/main/java/com/dating/chat/config/CacheConfig.java`
- **Line 50**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.
- **Line 54**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.
- **Line 58**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.
- **Line 62**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.
- **Line 65**: Null type safety – The expression of type `Duration` needs unchecked conversion to conform to `@NonNull Duration`.

---

## `backend/chat-service/src/main/java/com/dating/chat/config/RabbitMQConfig.java`
- **Line 196**: Null type safety – The expression of type `MessageConverter` needs unchecked conversion to conform to `@NonNull MessageConverter`.

---

## `backend/chat-service/src/main/java/com/dating/chat/config/WebSocketConfig.java`
- **Line 60**: Null type safety – The expression of type `String[]` needs unchecked conversion to conform to `@NonNull String[]`.
- **Line 65**: Null type safety – The expression of type `String[]` needs unchecked conversion to conform to `@NonNull String[]`.
- **Line 102**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 104**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 105**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 106**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 107**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.

---

## `backend/chat-service/src/main/java/com/dating/chat/controller/ChatWebSocketController.java`
- **Line 111**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 113**: Null type safety – The expression of type `ChatMessageEvent` needs unchecked conversion to conform to `@NonNull Object`.
- **Line 126**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 177**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.
- **Line 230**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.

---

## `backend/chat-service/src/main/java/com/dating/chat/controller/FileAttachmentController.java`
- **Line 113**: Null type safety – The expression of type `String` needs unchecked conversion to conform to `@NonNull String`.

---

## `backend/chat-service/src/main/java/com/dating/chat/listener/WebSocketEventListener.java`
- **Line 27**: The value of the field `messagingTemplate` is not used.
- **Line 49**: Potential null pointer – The method `getUser()` may return `null`.
- **Line 78**: Potential null pointer – The method `getUser()` may return `null`.
- **Line 98**: Potential null pointer – The method `getUser()` may return `null`.
- **Line 110**: Potential null pointer – The method `getUser()` may return `null`.

---

## `backend/chat-service/src/main/java/com/dating/chat/security/RateLimitingInterceptor.java`
- **Line 28**: Missing non‑null annotation – inherited method from `ChannelInterceptor` specifies this parameter as `@NonNull`.
- **Line 29**: Null type safety – The expression of type `Message<?>` needs unchecked conversion to conform to `@NonNull Message<?>`.
- **Line 45**: Potential null pointer – The method `getUser()` may return `null`.

---

## `backend/chat-service/src/main/java/com/dating/chat/security/WebSocketAuthInterceptor.java`
- **Line 34**: Missing non‑null annotation – inherited method from `ChannelInterceptor` specifies this parameter as `@NonNull`.
- **Line 35**: Null type safety – The expression of type `Message<?>` needs unchecked conversion to conform to `@NonNull Message<?>`.

---

## Service Classes (selected examples)
- **ChatMessageService.java**
  - **Line 95**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 120**: Null type safety – `UUID` needs unchecked conversion to `@NonNull UUID`.
  - **Line 180**: Null type safety – `Conversation` needs unchecked conversion to `@NonNull Conversation`.
  - **Line 200**: Null type safety – `UUID` needs unchecked conversion to `@NonNull UUID`.
- **ChatService.java**
  - **Line 133**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 166**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 168**: Null type safety – `ChatMessage` needs unchecked conversion to `@NonNull Object`.
  - **Line 176**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 178**: Null type safety – `ChatMessage` needs unchecked conversion to `@NonNull Object`.
  - **Line 201**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 203**: Null type safety – `ChatMessage` needs unchecked conversion to `@NonNull Object`.
- **FileAttachmentService.java**
  - **Line 92**: Null type safety – `FileAttachment` needs unchecked conversion to `@NonNull FileAttachment`.
  - **Line 114**: Null type safety – `UUID` needs unchecked conversion to `@NonNull UUID`.
- **IdempotencyService.java**
  - **Line 55**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 55**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.
  - **Line 86**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
- **MessageService.java**
  - **Line 64**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 87**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 102**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 111**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 128**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 146**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 167**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 185**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
  - **Line 199**: Null type safety – `Message` needs unchecked conversion to `@NonNull Message`.
- **PresenceService.java**
  - **Line 55**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 64**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.
  - **Line 71**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 81**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 88**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 93**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 136**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 145**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 150**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
- **PushNotificationService.java**
  - **Line 51**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 56**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 84**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 104**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 120**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 151**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 165**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
- **RateLimitService.java**
  - **Line 55**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 58**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 72**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 73**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 95**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.
  - **Line 96**: Null type safety – `String` needs unchecked conversion to `@NonNull String`.

---

## `backend/match-service/src/main/java/com/dating/match/config/CacheConfig.java`
- **Line 44**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.
- **Line 54**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.
- **Line 55**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.
- **Line 56**: Null type safety – `Duration` needs unchecked conversion to `@NonNull Duration`.

---

## `backend/match-service/src/main/java/com/dating/match/config/CacheWarmer.java`
- **Line 31**: The value of the field `cacheManager` is not used.

---

## `backend/match-service/src/main/java/com/dating/match/config/RabbitMQConfig.java`
- **Line 180**: Null type safety – `MessageConverter` needs unchecked conversion to `@NonNull MessageConverter`.

---

## `backend/match-service/src/main/java/com/dating/match/event/UserEventListener.java`
- **Line 30**: The value of the field `swipeRepository` is not used.

---

## `backend/match-service/src/main/java/com/dating/match/service/FeedService.java`
- **Line 115**: The method `calculateAge(LocalDate)` is never used locally.

---

## `backend/match-service/src/main/java/com/dating/match/service/MatchService.java`
- **Line 76**: Null type safety – `UUID` needs unchecked conversion to `@NonNull UUID`.

---

## `backend/match-service/src/main/java/com/dating/match/service/SwipeService.java`
- **Line 23**: The import `java.time.Instant` is never used.
- **Line 70**: Null type safety – `Swipe` needs unchecked conversion to `@NonNull Swipe`.
- **Line 143**: Null type safety – `Match` needs unchecked conversion to `@NonNull Match`.

---

## YAML Configuration Files
- **`backend/chat-service/src/main/resources/application.yml`**
  - Keys with special characters need escaping with `[]` (lines 49, 51, 52, 53).
  - Unknown property `chat` (line 102).
- **`backend/chat-service/src/main/resources/application-test.yml`**
  - Keys with special characters need escaping (lines 28, 29).
  - Unknown property `security` (line 31).

---

## Common Issues Across the Codebase
- **Unused imports / fields / local variables** – many files contain imports or fields that are never referenced.
- **Missing `@NonNull` annotations** – several overridden methods lack the required non‑null annotation on parameters.
- **Potential null‑pointer accesses** – calls to `getUser()` in several listeners may return `null`.
- **Deprecated JWT builder methods** – `setSubject`, `setIssuedAt`, `setExpiration`, `setIssuer` are marked deprecated in test files.
- **TODO comments** – present in various service classes indicating pending implementation work.

---

*End of comprehensive IDE warnings list.*
