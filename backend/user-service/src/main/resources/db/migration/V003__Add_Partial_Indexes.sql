-- ============================================================================
-- Flyway Migration V003: Add Partial and DESC Indexes for Performance
-- ============================================================================
-- Purpose: Add specialized indexes that cannot be defined via JPA @Index
-- These include partial indexes (with WHERE clauses) and DESC ordering indices
-- ============================================================================

-- Partial index for refresh tokens (only active, non-revoked tokens)
-- Improves performance for token validation queries that check revoked = false
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_active
    ON refresh_tokens(revoked)
    WHERE revoked = false;

-- DESC ordering indexes for common "recent first" queries
-- These optimize ORDER BY ... DESC LIMIT queries which are very common

-- Users by creation date (for admin dashboards, new user displays)
CREATE INDEX IF NOT EXISTS idx_users_created_at_desc
    ON users(created_at DESC);

-- Swipes by creation date (for activity feeds, analytics)
CREATE INDEX IF NOT EXISTS idx_swipes_created_at_desc
    ON swipes(created_at DESC);

-- Messages by creation date (for "most recent messages" queries)
CREATE INDEX IF NOT EXISTS idx_messages_created_at_desc
    ON messages(created_at DESC);

-- Messages by match + created_at DESC (for chat history pagination)
-- This is the most critical index for chat performance
CREATE INDEX IF NOT EXISTS idx_messages_match_created_desc
    ON messages(match_id, created_at DESC);

-- Audit logs by creation date (for recent activity tracking)
CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at_desc
    ON audit_logs(created_at DESC);

-- ============================================================================
-- Note: Partial index for messages.status with deleted_at IS NULL is not
-- included here because the messages table may not have a deleted_at column
-- in all schema configurations. Add if needed for soft-delete functionality.
-- ============================================================================
