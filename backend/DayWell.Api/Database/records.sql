-- Authors: C, D. NULL index entries allow multiple workouts and deleted sleeps.
CREATE TABLE IF NOT EXISTS wellness_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    kind ENUM('exercise','sleep') NOT NULL,
    record_day DATE NOT NULL,
    duration_min INT NOT NULL,
    activity VARCHAR(60) NULL,
    note VARCHAR(300) NULL,
    version INT NOT NULL DEFAULT 1,
    request_id CHAR(36) CHARACTER SET ascii NOT NULL,
    deleted_at DATETIME(6) NULL,
    CONSTRAINT fk_records_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uq_user_request (user_id, request_id),
    UNIQUE KEY uq_active_sleep (user_id, (IF(kind='sleep' AND deleted_at IS NULL, record_day, NULL))),
    KEY ix_user_day (user_id, kind, deleted_at, record_day DESC, id DESC),
    CHECK (duration_min BETWEEN 1 AND 1440),
    CHECK (kind <> 'exercise' OR (activity IS NOT NULL AND CHAR_LENGTH(TRIM(activity)) > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
