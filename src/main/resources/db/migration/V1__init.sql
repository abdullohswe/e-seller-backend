-- Schema from Technical Requirements, section 8 (Data model).

CREATE TABLE users (
    telegram_id   BIGINT PRIMARY KEY,
    first_name    TEXT,
    username      TEXT,
    language      VARCHAR(5)  NOT NULL DEFAULT 'uz',
    plan          VARCHAR(20) NOT NULL DEFAULT 'FREE',
    plan_until    TIMESTAMPTZ,
    quiet_from    TIME,
    quiet_to      TIME,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE shops (
    id                  BIGSERIAL PRIMARY KEY,
    telegram_id         BIGINT      NOT NULL REFERENCES users (telegram_id) ON DELETE CASCADE,
    uzum_shop_id        BIGINT      NOT NULL,
    name                TEXT        NOT NULL,
    api_token_enc       TEXT        NOT NULL,
    cabinet_token_enc   TEXT,
    low_threshold       INT         NOT NULL DEFAULT 5,
    alert_out_of_stock  BOOLEAN     NOT NULL DEFAULT TRUE,
    alert_low_stock     BOOLEAN     NOT NULL DEFAULT TRUE,
    alert_reviews       BOOLEAN     NOT NULL DEFAULT TRUE,
    alert_questions     BOOLEAN     NOT NULL DEFAULT TRUE,
    token_status        VARCHAR(20) NOT NULL DEFAULT 'OK',
    last_checked_at     TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (telegram_id, uzum_shop_id)
);

CREATE TABLE sku_stock (
    shop_id      BIGINT      NOT NULL REFERENCES shops (id) ON DELETE CASCADE,
    sku_id       BIGINT      NOT NULL,
    product_id   BIGINT,
    title        TEXT,
    sku_title    TEXT,
    photo_url    TEXT,
    barcode      TEXT,
    qty_fbo      INT         NOT NULL DEFAULT 0,
    qty_fbs      INT         NOT NULL DEFAULT 0,
    alert_state  VARCHAR(10) NOT NULL DEFAULT 'OK', -- OK | LOW | OUT
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (shop_id, sku_id)
);

CREATE TABLE reviews (
    id              BIGSERIAL PRIMARY KEY,
    shop_id         BIGINT      NOT NULL REFERENCES shops (id) ON DELETE CASCADE,
    uzum_review_id  TEXT        NOT NULL,
    product_title   TEXT,
    stars           SMALLINT,
    text            TEXT,
    buyer_name      TEXT,
    created_at      TIMESTAMPTZ,
    replied         BOOLEAN     NOT NULL DEFAULT FALSE,
    reply_text      TEXT,
    seen_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (shop_id, uzum_review_id)
);

CREATE TABLE questions (
    id                BIGSERIAL PRIMARY KEY,
    shop_id           BIGINT      NOT NULL REFERENCES shops (id) ON DELETE CASCADE,
    uzum_question_id  TEXT        NOT NULL,
    product_title     TEXT,
    text              TEXT,
    buyer_name        TEXT,
    created_at        TIMESTAMPTZ,
    replied           BOOLEAN     NOT NULL DEFAULT FALSE,
    reply_text        TEXT,
    seen_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (shop_id, uzum_question_id)
);

CREATE TABLE alerts_log (
    id                   BIGSERIAL PRIMARY KEY,
    shop_id              BIGINT      NOT NULL REFERENCES shops (id) ON DELETE CASCADE,
    type                 VARCHAR(20) NOT NULL, -- OUT_OF_STOCK | LOW_STOCK | REVIEW | QUESTION
    ref_id               TEXT        NOT NULL,
    telegram_message_id  BIGINT,
    sent_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX alerts_log_shop_type_ref ON alerts_log (shop_id, type, ref_id);
