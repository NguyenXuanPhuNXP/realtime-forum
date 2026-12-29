USE realtime_forum;

CREATE TABLE IF NOT EXISTS post_metadata (
  post_id BIGINT PRIMARY KEY,
  edited_at DATETIME(6),
  pinned_at DATETIME(6),
  FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS saved_posts (
  user_id BIGINT NOT NULL,
  post_id BIGINT NOT NULL,
  saved_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id, post_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS post_reports (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  post_id BIGINT NOT NULL,
  reporter_id BIGINT NOT NULL,
  reason VARCHAR(500) NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  resolved_at DATETIME(6),
  resolved_by BIGINT,
  UNIQUE KEY uq_post_report (post_id, reporter_id),
  KEY idx_pending_reports (resolved_at, id),
  FOREIGN KEY (post_id) REFERENCES posts(id),
  FOREIGN KEY (reporter_id) REFERENCES users(id),
  FOREIGN KEY (resolved_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  recipient_id BIGINT NOT NULL,
  actor_id BIGINT NOT NULL,
  post_id BIGINT NOT NULL,
  comment_id BIGINT,
  kind VARCHAR(8) NOT NULL,
  target_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  read_at DATETIME(6),
  UNIQUE KEY uq_notification_event (recipient_id, actor_id, kind, target_id),
  KEY idx_notifications_recipient (recipient_id, id),
  KEY idx_notifications_unread (recipient_id, read_at),
  FOREIGN KEY (recipient_id) REFERENCES users(id),
  FOREIGN KEY (actor_id) REFERENCES users(id),
  FOREIGN KEY (post_id) REFERENCES posts(id),
  FOREIGN KEY (comment_id) REFERENCES comments(id)
);
