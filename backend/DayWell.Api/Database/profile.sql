-- Author: A. An absent row represents a new account with no user-defined targets.
CREATE TABLE IF NOT EXISTS user_profiles (
    user_id BIGINT PRIMARY KEY,
    display_name VARCHAR(40) NULL,
    avatar VARCHAR(12) NOT NULL,
    birth_year SMALLINT UNSIGNED NULL,
    height_cm SMALLINT UNSIGNED NULL,
    weight_kg DECIMAL(4,1) NULL,
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wellness_goals (
    user_id BIGINT PRIMARY KEY,
    sleep_min SMALLINT UNSIGNED NULL,
    exercise_min SMALLINT UNSIGNED NULL,
    CONSTRAINT fk_goals_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_sleep_min CHECK (sleep_min BETWEEN 1 AND 1440),
    CONSTRAINT chk_exercise_min CHECK (exercise_min BETWEEN 1 AND 1440)
) ENGINE=InnoDB;
