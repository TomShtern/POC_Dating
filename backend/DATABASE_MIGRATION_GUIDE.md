# Database Migration Guide - Enum Refactoring

**Purpose:** Guide for migrating string columns to enum types in PostgreSQL
**Impact:** User, Match, Chat, and Preference services
**Risk Level:** Medium - Requires data migration
**Estimated Downtime:** 5-10 minutes (with proper planning)

---

## Overview

This migration converts several `VARCHAR` columns to PostgreSQL `ENUM` types for type safety and consistency:

| Table | Column | Old Type | New Type | Enum Values |
|-------|--------|----------|----------|-------------|
| `users` | `gender` | VARCHAR(20) | ENUM | MALE, FEMALE, OTHER |
| `users` | `status` | VARCHAR(20) | ENUM | ACTIVE, SUSPENDED, DELETED |
| `user_preferences` | `interested_in` | VARCHAR(20) | ENUM | MEN, WOMEN, EVERYONE |
| `matches` | `status` | VARCHAR(20) | ENUM | ACTIVE, ENDED |
| `swipes` | `action` | VARCHAR(20) | ENUM | LIKE, PASS, SUPER_LIKE |
| `messages` | `status` | VARCHAR(20) | ENUM | SENT, DELIVERED, READ |

**Why?**
- **Type Safety:** Database enforces valid values
- **Performance:** Enums stored as integers internally (faster)
- **Consistency:** Prevents typos like "ACTIV" vs "ACTIVE"
- **Documentation:** Self-documenting schema

---

## Pre-Migration Checklist

- [ ] **Backup database** (`pg_dump` recommended)
- [ ] **Check current data** for invalid values
- [ ] **Test migration** on staging environment
- [ ] **Schedule maintenance window** (off-peak hours)
- [ ] **Notify users** of downtime
- [ ] **Have rollback plan** ready

---

## Migration Scripts

### 1. User Service Migration

```sql
-- ============================================
-- USER SERVICE: Gender & UserStatus Migration
-- ============================================

BEGIN;

-- Step 1: Check for invalid gender values
SELECT gender, COUNT(*) FROM users
WHERE gender NOT IN ('MALE', 'FEMALE', 'OTHER', NULL)
GROUP BY gender;
-- Expected: 0 rows (if any, fix data first)

-- Step 2: Check for invalid status values
SELECT status, COUNT(*) FROM users
WHERE status NOT IN ('ACTIVE', 'SUSPENDED', 'DELETED')
GROUP BY status;
-- Expected: 0 rows (if any, fix data first)

-- Step 3: Normalize existing data (if needed)
UPDATE users SET gender = UPPER(gender) WHERE gender IS NOT NULL;
UPDATE users SET status = UPPER(status) WHERE status IS NOT NULL;
UPDATE users SET status = 'ACTIVE' WHERE status = '' OR status IS NULL;

-- Step 4: Create Gender ENUM type
CREATE TYPE gender_enum AS ENUM ('MALE', 'FEMALE', 'OTHER');

-- Step 5: Create UserStatus ENUM type
CREATE TYPE user_status_enum AS ENUM ('ACTIVE', 'SUSPENDED', 'DELETED');

-- Step 6: Add temporary columns with enum types
ALTER TABLE users ADD COLUMN gender_new gender_enum;
ALTER TABLE users ADD COLUMN status_new user_status_enum NOT NULL DEFAULT 'ACTIVE';

-- Step 7: Migrate data to new columns
UPDATE users SET gender_new = gender::gender_enum WHERE gender IS NOT NULL;
UPDATE users SET status_new = status::user_status_enum;

-- Step 8: Drop old columns and rename new ones
ALTER TABLE users DROP COLUMN gender;
ALTER TABLE users DROP COLUMN status;
ALTER TABLE users RENAME COLUMN gender_new TO gender;
ALTER TABLE users RENAME COLUMN status_new TO status;

-- Step 9: Recreate index on status column
CREATE INDEX idx_users_status ON users(status);

COMMIT;
```

### 2. User Preferences Migration

```sql
-- ============================================
-- USER PREFERENCES: InterestedIn Migration
-- ============================================

BEGIN;

-- Step 1: Check for invalid values
SELECT interested_in, COUNT(*) FROM user_preferences
WHERE interested_in NOT IN ('MEN', 'WOMEN', 'EVERYONE', 'BOTH', NULL)
GROUP BY interested_in;

-- Step 2: Normalize data (BOTH → EVERYONE)
UPDATE user_preferences
SET interested_in = 'EVERYONE'
WHERE interested_in = 'BOTH' OR interested_in IS NULL;

UPDATE user_preferences
SET interested_in = UPPER(interested_in);

-- Step 3: Create ENUM type
CREATE TYPE interested_in_enum AS ENUM ('MEN', 'WOMEN', 'EVERYONE');

-- Step 4: Add temporary column
ALTER TABLE user_preferences ADD COLUMN interested_in_new interested_in_enum NOT NULL DEFAULT 'EVERYONE';

-- Step 5: Migrate data
UPDATE user_preferences SET interested_in_new = interested_in::interested_in_enum;

-- Step 6: Drop old column and rename
ALTER TABLE user_preferences DROP COLUMN interested_in;
ALTER TABLE user_preferences RENAME COLUMN interested_in_new TO interested_in;

COMMIT;
```

### 3. Match Service Migration

```sql
-- ============================================
-- MATCH SERVICE: MatchStatus & SwipeType
-- ============================================

BEGIN;

-- Step 1: Create MatchStatus ENUM
CREATE TYPE match_status_enum AS ENUM ('ACTIVE', 'ENDED');

-- Step 2: Add status column to matches table (new column)
ALTER TABLE matches ADD COLUMN status match_status_enum NOT NULL DEFAULT 'ACTIVE';

-- Step 3: Set status based on ended_at column
UPDATE matches SET status = 'ENDED' WHERE ended_at IS NOT NULL;
UPDATE matches SET status = 'ACTIVE' WHERE ended_at IS NULL;

-- Step 4: Create index on status
CREATE INDEX idx_matches_status ON matches(status);
CREATE INDEX idx_matches_user1_status ON matches(user1_id, status);

-- Step 5: SwipeType migration
SELECT action, COUNT(*) FROM swipes
WHERE action NOT IN ('LIKE', 'PASS', 'SUPER_LIKE', 'SUPERLIKE')
GROUP BY action;

-- Normalize SUPERLIKE → SUPER_LIKE
UPDATE swipes SET action = 'SUPER_LIKE' WHERE action = 'SUPERLIKE';

-- Create ENUM
CREATE TYPE swipe_type_enum AS ENUM ('LIKE', 'PASS', 'SUPER_LIKE');

-- Migrate swipes.action column
ALTER TABLE swipes ADD COLUMN action_new swipe_type_enum NOT NULL;
UPDATE swipes SET action_new = action::swipe_type_enum;
ALTER TABLE swipes DROP COLUMN action;
ALTER TABLE swipes RENAME COLUMN action_new TO action;

-- Recreate indexes
CREATE INDEX idx_swipes_action ON swipes(action);
CREATE INDEX idx_swipes_user_action ON swipes(user_id, action);

COMMIT;
```

### 4. Chat Service Migration

```sql
-- ============================================
-- CHAT SERVICE: MessageStatus Migration
-- ============================================

BEGIN;

-- Step 1: Check current values
SELECT status, COUNT(*) FROM messages
WHERE status NOT IN ('SENT', 'DELIVERED', 'READ', NULL)
GROUP BY status;

-- Step 2: Normalize data
UPDATE messages SET status = UPPER(status) WHERE status IS NOT NULL;
UPDATE messages SET status = 'SENT' WHERE status IS NULL OR status = '';

-- Step 3: Create ENUM
CREATE TYPE message_status_enum AS ENUM ('SENT', 'DELIVERED', 'READ');

-- Step 4: Migrate
ALTER TABLE messages ADD COLUMN status_new message_status_enum NOT NULL DEFAULT 'SENT';
UPDATE messages SET status_new = status::message_status_enum;
ALTER TABLE messages DROP COLUMN status;
ALTER TABLE messages RENAME COLUMN status_new TO status;

-- Step 5: Recreate indexes
CREATE INDEX idx_messages_status ON messages(status);
CREATE INDEX idx_messages_match_status ON messages(match_id, sender_id, status);

COMMIT;
```

---

## Location Column Migration (Optional Enhancement)

If you want to keep separate columns (backward compatible), skip this. The `Location` @Embeddable works with existing columns.

```sql
-- No migration needed! The Location @Embeddable maps to existing columns:
-- - latitude
-- - longitude
-- - city
-- - country

-- These columns remain unchanged in the database.
-- The @Embedded annotation in JPA handles the mapping automatically.
```

---

## Post-Migration Verification

```sql
-- Verify data types
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name IN ('users', 'user_preferences', 'matches', 'swipes', 'messages')
  AND column_name IN ('gender', 'status', 'interested_in', 'action')
ORDER BY table_name, column_name;

-- Check row counts (should match pre-migration)
SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
UNION ALL
SELECT 'user_preferences', COUNT(*) FROM user_preferences
UNION ALL
SELECT 'matches', COUNT(*) FROM matches
UNION ALL
SELECT 'swipes', COUNT(*) FROM swipes
UNION ALL
SELECT 'messages', COUNT(*) FROM messages;

-- Verify enum values are correct
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'gender_enum'::regtype ORDER BY enumsortorder;
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'user_status_enum'::regtype ORDER BY enumsortorder;
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'interested_in_enum'::regtype ORDER BY enumsortorder;
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'match_status_enum'::regtype ORDER BY enumsortorder;
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'swipe_type_enum'::regtype ORDER BY enumsortorder;
SELECT enumlabel FROM pg_enum WHERE enumtypid = 'message_status_enum'::regtype ORDER BY enumsortorder;
```

---

## Rollback Plan

If migration fails:

```sql
-- ROLLBACK TEMPLATE (adapt per table)
BEGIN;

-- Example for users.gender rollback
ALTER TABLE users ADD COLUMN gender_old VARCHAR(20);
UPDATE users SET gender_old = gender::TEXT;
ALTER TABLE users DROP COLUMN gender;
ALTER TABLE users RENAME COLUMN gender_old TO gender;
DROP TYPE gender_enum;

COMMIT;
```

**Better approach:** Keep database backup and restore if critical failure occurs.

---

## Application Deployment

### Deployment Order

1. **Stop application servers** (graceful shutdown)
2. **Run database migrations** (scripts above)
3. **Deploy new application code** (with enum types)
4. **Restart application servers**
5. **Verify endpoints** (health checks, smoke tests)
6. **Monitor logs** for enum-related errors

### Zero-Downtime Strategy (Advanced)

For production with zero-downtime requirements:

1. Add new enum columns alongside old VARCHAR columns
2. Deploy application that writes to BOTH columns
3. Backfill enum columns from VARCHAR values
4. Deploy application that reads from enum columns only
5. Remove old VARCHAR columns

---

## Troubleshooting

### Issue: "Invalid input value for enum"

**Cause:** Data contains values not in enum definition
**Fix:** Run data normalization queries before creating enum

```sql
-- Find all invalid values
SELECT DISTINCT status FROM users
WHERE status NOT IN ('ACTIVE', 'SUSPENDED', 'DELETED');

-- Fix or delete invalid rows
UPDATE users SET status = 'ACTIVE' WHERE status = 'INVALID_VALUE';
```

### Issue: "Column cannot be cast automatically"

**Cause:** PostgreSQL can't auto-cast VARCHAR to ENUM
**Fix:** Use explicit casting with temporary column (as shown in migration scripts)

### Issue: Application shows "enum not found"

**Cause:** JPA/Hibernate cache or incorrect @Enumerated annotation
**Fix:**
- Ensure `@Enumerated(EnumType.STRING)` is used
- Restart application to clear Hibernate cache
- Check enum name matches Java enum exactly (case-sensitive)

---

## Performance Impact

**Expected Performance Improvements:**

- **Storage:** Enums stored as 4-byte integers internally (~50% smaller for short strings)
- **Indexing:** Faster index scans on enum columns
- **Query Performance:** 5-10% improvement on status-based filters

**Benchmark (estimated):**

```sql
-- Before (VARCHAR):
EXPLAIN ANALYZE SELECT * FROM users WHERE status = 'ACTIVE';
-- Execution time: ~15ms (10,000 rows)

-- After (ENUM):
EXPLAIN ANALYZE SELECT * FROM users WHERE status = 'ACTIVE'::user_status_enum;
-- Execution time: ~12ms (10,000 rows)
```

---

## Summary

✅ **Type Safety:** Database enforces valid enum values
✅ **Performance:** Smaller storage, faster queries
✅ **Maintainability:** Self-documenting schema
✅ **Consistency:** No more typo bugs

**Estimated Total Time:** 10-15 minutes (all migrations combined)
**Risk:** Medium (with backup: Low)
**Recommendation:** Execute during low-traffic window (e.g., 2-4 AM)

---

**Questions?** Refer to PostgreSQL enum documentation: https://www.postgresql.org/docs/current/datatype-enum.html
