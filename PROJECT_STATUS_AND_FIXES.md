# POC Dating App - Current Status & Fixes

## Project Overview
- **Status**: ✅ Compiles successfully (all 8 modules)
- **Tests**: ❌ 2 failing tests in recommendation service
- **Architecture**: 8 Spring Boot microservices (Java 21, Spring Boot 3.4.12)
- **Database**: PostgreSQL with RabbitMQ messaging
- **UI**: Vaadin 24.3 frontend
- **Build Tool**: Maven 3.9.11 (via Chocolatey)

## Current State Assessment

### ✅ What's Working
- **Compilation**: All services compile without errors
- **Dependencies**: All Maven dependencies resolve correctly
- **Project Structure**: Proper multi-module setup with shared libraries
- **Code Quality**: Well-structured Spring Boot applications with proper annotations

### ❌ Issues Found

## Critical Issues (Fix Today - 9 minutes total)

### 1. Missing AuditLog Entity
**Problem**: `AuditLog` JPA entity is completely missing despite `audit_logs` table existing in database
**Impact**: Audit trail functionality is non-functional, potential compliance issues
**Severity**: CRITICAL

**Files to Create**: `backend/user-service/src/main/java/com/dating/user/model/AuditLog.java`

**Fix**:
```java
package com.dating.user.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "idx_audit_logs_entity", columnList = "entity_type, entity_id"),
    @Index(name = "idx_audit_logs_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "entity_type", length = 100)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "action", length = 50)
    private String action;  // CREATE, UPDATE, DELETE

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "changes", columnDefinition = "jsonb")
    private Map<String, Object> changes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
```

**Time**: 5 minutes

---

### 2. Message Entity Schema Mismatch
**Problem**: Column length mismatch (entity uses 50, schema expects 20 for status field)
**Impact**: Potential data truncation or schema misalignment
**Severity**: CRITICAL

**File to Edit**: `backend/chat-service/src/main/java/com/dating/chat/model/Message.java`

**Current Code** (Line 57):
```java
@Column(nullable = false, length = 50)
private MessageStatus status = MessageStatus.SENT;
```

**Fix**:
```java
@Column(nullable = false, length = 20)
private MessageStatus status = MessageStatus.SENT;
```

**Time**: 1 minute

---

### 3. Message Entity Missing Composite Index
**Problem**: Missing composite index on (match_id, created_at) for chat history queries
**Impact**: Poor query performance for chat message retrieval
**Severity**: CRITICAL

**File to Edit**: `backend/chat-service/src/main/java/com/dating/chat/model/Message.java`

**Current @Table annotation** (Lines 19-24):
```java
@Table(name = "messages", indexes = {
    @Index(name = "idx_messages_match_id", columnList = "match_id"),
    @Index(name = "idx_messages_sender", columnList = "sender_id"),
    @Index(name = "idx_messages_status", columnList = "status"),
    @Index(name = "idx_messages_created", columnList = "created_at")
})
```

**Fix**:
```java
@Table(name = "messages", indexes = {
    @Index(name = "idx_messages_match_id", columnList = "match_id"),
    @Index(name = "idx_messages_sender_id", columnList = "sender_id"),
    @Index(name = "idx_messages_status", columnList = "status"),
    @Index(name = "idx_messages_created_at", columnList = "created_at"),
    @Index(name = "idx_messages_match_created", columnList = "match_id, created_at")
})
```

**Time**: 1 minute

---

## High Priority Issues (Fix This Week - 2 minutes)

### 4. Redundant RefreshToken Index
**Problem**: Unnecessary index on `token_hash` column (already has UNIQUE constraint)
**Impact**: Slight performance overhead, bloated index maintenance
**Severity**: HIGH

**File to Edit**: `backend/user-service/src/main/java/com/dating/user/model/RefreshToken.java`

**Current @Table annotation** (Lines 20-26):
```java
@Table(name = "refresh_tokens", indexes = {
    @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
    @Index(name = "idx_refresh_tokens_token_hash", columnList = "token_hash"),
    @Index(name = "idx_refresh_tokens_expires_at", columnList = "expires_at"),
    @Index(name = "idx_refresh_tokens_revoked", columnList = "revoked")
})
```

**Fix**:
```java
@Table(name = "refresh_tokens", indexes = {
    @Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
    @Index(name = "idx_refresh_tokens_expires_at", columnList = "expires_at"),
    @Index(name = "idx_refresh_tokens_revoked", columnList = "revoked")
})
```

**Time**: 1 minute

---

### 5. Missing Flyway Migration for Partial/DESC Indexes
**Problem**: JPA @Index doesn't support WHERE clauses or DESC ordering
**Impact**: Missing performance optimizations for common query patterns
**Severity**: HIGH

**File to Create**: `backend/user-service/src/main/resources/db/migration/V003__Add_Partial_Indexes.sql`

**Content**:
```sql
-- Partial index for messages status (only non-deleted messages)
CREATE INDEX idx_messages_status ON messages(status) WHERE deleted_at IS NULL;

-- Partial index for refresh tokens (only active tokens)
CREATE INDEX idx_refresh_tokens_revoked ON refresh_tokens(revoked) WHERE revoked = false;

-- Indexes with DESC ordering
CREATE INDEX idx_users_created_at ON users(created_at DESC);
CREATE INDEX idx_swipes_created_at ON swipes(created_at DESC);
CREATE INDEX idx_messages_created_at ON messages(created_at DESC);
CREATE INDEX idx_messages_match_created ON messages(match_id, created_at DESC);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at DESC);
```

**Time**: 2 minutes

---

## Test Failures (Investigate & Fix)

### 6. ActivityScorerTest - 1 Failure
**Problem**: Unknown test failure in recommendation scoring logic
**Impact**: Recommendation algorithm may not work correctly
**Severity**: HIGH

**Investigation Steps**:
1. Run the specific failing test:
```bash
cd POC_Dating/backend
mvn test -Dtest=ActivityScorerTest -pl recommendation-service
```

2. Check test output for failure details
3. Examine the test code and implementation

### 7. GenderPreferenceScorerTest - 1 Failure
**Problem**: Unknown test failure in gender preference scoring
**Impact**: Gender-based matching may not work correctly
**Severity**: HIGH

**Investigation Steps**:
1. Run the specific failing test:
```bash
cd POC_Dating/backend
mvn test -Dtest=GenderPreferenceScorerTest -pl recommendation-service
```

2. Check test output for failure details
3. Examine the test code and implementation

---

## Code Quality Issues (Optional - Fix When Convenient)

### 8. Mockito Agent Loading Warnings
**Problem**: Deprecated dynamic agent loading warnings
**Impact**: None (cosmetic), but indicates outdated testing setup
**Severity**: LOW

**Fix**: Add Mockito agent to build configuration or update to newer version

### 9. Bootstrap Classpath Warnings
**Problem**: JVM warnings about bootstrap classpath modifications
**Impact**: None (cosmetic), indicates non-standard JVM configuration
**Severity**: LOW

---

## Priority Matrix

| Issue | Priority | Time | Risk | Impact |
|-------|----------|------|------|--------|
| Missing AuditLog Entity | CRITICAL | 5 min | HIGH | Audit functionality broken |
| Message Schema Mismatch | CRITICAL | 1 min | MEDIUM | Data integrity issues |
| Message Missing Index | CRITICAL | 1 min | MEDIUM | Performance degradation |
| Redundant RefreshToken Index | HIGH | 1 min | LOW | Minor performance impact |
| Missing Flyway Migration | HIGH | 2 min | MEDIUM | Missing optimizations |
| Test Failures | HIGH | 30+ min | HIGH | Core functionality broken |
| Code Quality Warnings | LOW | 10 min | LOW | Cosmetic only |

**Total Critical Time**: 9 minutes
**Total High Priority Time**: 2 minutes
**Total Investigation Time**: TBD (depends on test failure complexity)

---

## Verification Steps

After making changes, verify:

### 1. Compilation Check
```bash
cd POC_Dating/backend
mvn clean compile
```

### 2. Entity Scanning
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--debug" | grep -i "entity\|table"
```

### 3. Database Schema Alignment
```bash
# Connect to database and check tables
docker exec -it dating_postgres psql -U dating_user -d dating_db -c "\d audit_logs"
docker exec -it dating_postgres psql -U dating_user -d dating_db -c "\d messages"
```

### 4. Index Verification
```bash
docker exec -it dating_postgres psql -U dating_user -d dating_db -c "\di"
```

### 5. Test Execution
```bash
mvn test
```

### 6. Health Checks
```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8080/actuator/health
```

---

## Next Steps

1. **Immediate (Today)**: Fix the 3 critical schema/entity issues (9 minutes)
2. **This Week**: Address high priority issues and investigate test failures
3. **Ongoing**: Monitor for additional issues and maintain code quality

## Files Modified/Created Summary

**Created:**
- `backend/user-service/src/main/java/com/dating/user/model/AuditLog.java`
- `backend/user-service/src/main/resources/db/migration/V003__Add_Partial_Indexes.sql`

**Modified:**
- `backend/chat-service/src/main/java/com/dating/chat/model/Message.java`
- `backend/user-service/src/main/java/com/dating/user/model/RefreshToken.java`

---

*Generated: December 12, 2025*
*Status: Ready for implementation*
*Total Issues: 9 (3 Critical, 2 High, 2 Test Failures, 2 Low Priority)*