-- Performance Indexes for POC Dating App

-- User Service Indexes
CREATE INDEX IF NOT EXISTS idx_users_location ON users(city, country);
-- Note: Geo-spatial queries would use PostGIS, but for POC we index columns
CREATE INDEX IF NOT EXISTS idx_preferences_user_id ON user_preferences(user_id);

-- Match Service Indexes
-- Critical for "Get my matches" query
CREATE INDEX IF NOT EXISTS idx_matches_pair ON matches(user1_id, user2_id);
CREATE INDEX IF NOT EXISTS idx_matches_user1_active ON matches(user1_id, ended_at);
CREATE INDEX IF NOT EXISTS idx_matches_user2_active ON matches(user2_id, ended_at);

-- Swipe Indexes
-- Critical for "Find candidates" (exclude swiped)
CREATE INDEX IF NOT EXISTS idx_swipes_user_target ON swipes(user_id, target_user_id);
CREATE INDEX IF NOT EXISTS idx_swipes_target_action ON swipes(target_user_id, action);

-- Chat Service Indexes
-- Critical for loading chat history
CREATE INDEX IF NOT EXISTS idx_messages_match_created ON messages(match_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_messages_sender ON messages(sender_id);

-- Recommendation Service Indexes
CREATE INDEX IF NOT EXISTS idx_recommendations_user_score ON recommendations(user_id, score DESC);
