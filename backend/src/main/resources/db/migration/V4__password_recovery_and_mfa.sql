-- Enlaces de recuperación y segundo paso del ingreso. Solo se guarda el hash del token.
CREATE TABLE one_time_tokens (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    varchar(20) NOT NULL CHECK (purpose IN ('PASSWORD_RESET', 'MFA_CHALLENGE')),
    token_hash char(64)    NOT NULL UNIQUE,
    created_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL
);
CREATE INDEX idx_one_time_tokens_user ON one_time_tokens (user_id, purpose);
CREATE INDEX idx_one_time_tokens_expires ON one_time_tokens (expires_at);

-- last_used_step impide usar dos veces el mismo código.
CREATE TABLE mfa_credentials (
    user_id        uuid    PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    secret_cipher  text    NOT NULL,
    confirmed      boolean NOT NULL DEFAULT false,
    last_used_step bigint  NOT NULL DEFAULT 0
);

CREATE TABLE mfa_recovery_codes (
    user_id   uuid     NOT NULL REFERENCES mfa_credentials (user_id) ON DELETE CASCADE,
    code_hash char(64) NOT NULL,
    PRIMARY KEY (user_id, code_hash)
);
