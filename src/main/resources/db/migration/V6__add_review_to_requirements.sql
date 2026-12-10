ALTER TABLE requirements
    ADD COLUMN status text NOT NULL DEFAULT 'APPROVED',
    ADD COLUMN reviewed_by varchar(255),
    ADD COLUMN reviewed_at timestamptz,
    ADD COLUMN review_comment text,
    ADD CONSTRAINT requirements_status_check CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    ADD CONSTRAINT requirements_review_comment_check CHECK (char_length(review_comment) <= 2000);
