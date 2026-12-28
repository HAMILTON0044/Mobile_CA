-- Author: lycalyc. A row is one completed exchange. All timestamps UTC.
CREATE TABLE IF NOT EXISTS chat_turns (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_key VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    request_key VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    parent_id BIGINT NOT NULL,
    question TEXT NOT NULL,
    answer MEDIUMTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    CONSTRAINT fk_chat_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uq_chat_retry (user_id, request_key),
    UNIQUE KEY uq_chat_order (user_id, session_key, parent_id),
    INDEX ix_chat_history (user_id, session_key, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
