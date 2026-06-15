ALTER TABLE posts ADD COLUMN timezone VARCHAR(50) NULL AFTER scheduled_at;
ALTER TABLE posts ADD COLUMN retry_count INT NOT NULL DEFAULT 0 AFTER timezone;
ALTER TABLE posts ADD COLUMN last_retry_at DATETIME NULL AFTER retry_count;

CREATE INDEX idx_posts_timezone ON posts (timezone);

CREATE TABLE scheduled_task_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    planned_time DATETIME NOT NULL,
    actual_time DATETIME NULL,
    result VARCHAR(20) NOT NULL,
    retry_attempt INT NOT NULL DEFAULT 0,
    error_message TEXT NULL,
    duration_ms BIGINT NULL,
    created_at DATETIME NOT NULL,
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE INDEX idx_task_logs_post_id ON scheduled_task_logs (post_id);
CREATE INDEX idx_task_logs_result ON scheduled_task_logs (result);
CREATE INDEX idx_task_logs_created_at ON scheduled_task_logs (created_at);

CREATE TABLE post_previews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    token VARCHAR(64) NOT NULL UNIQUE,
    expires_at DATETIME NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE INDEX idx_previews_token ON post_previews (token);
CREATE INDEX idx_previews_expires_at ON post_previews (expires_at);

CREATE TABLE batch_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL,
    name VARCHAR(200) NULL,
    cron_expression VARCHAR(100) NULL,
    repeat_interval_days INT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    timezone VARCHAR(50) NOT NULL DEFAULT 'Asia/Shanghai',
    publish_time TIME NOT NULL DEFAULT '09:00:00',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    post_ids JSON NULL,
    assigned_count INT NOT NULL DEFAULT 0,
    published_count INT NOT NULL DEFAULT 0,
    failed_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NULL,
    FOREIGN KEY (author_id) REFERENCES users(id)
);

CREATE INDEX idx_batch_schedules_author ON batch_schedules (author_id);
CREATE INDEX idx_batch_schedules_status ON batch_schedules (status);
