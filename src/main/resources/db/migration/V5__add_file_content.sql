ALTER TABLE files
    ADD COLUMN ingestion_status text NOT NULL DEFAULT 'AWAITING_CONTENT',
    ADD COLUMN object_key text,
    ADD COLUMN content_type varchar(255),
    ADD COLUMN size_bytes bigint,
    ADD COLUMN sha256 char(64),
    ADD COLUMN original_file_name varchar(255),
    ADD COLUMN acquisition_method text,
    ADD COLUMN stored_at timestamptz,
    ADD COLUMN stored_by varchar(255),
    ADD COLUMN ingested_at timestamptz,
    ADD CONSTRAINT files_object_key_key UNIQUE (object_key),
    ADD CONSTRAINT files_ingestion_status_check
        CHECK (ingestion_status IN ('AWAITING_CONTENT', 'STORED', 'INGESTED')),
    ADD CONSTRAINT files_size_bytes_check CHECK (size_bytes > 0),
    ADD CONSTRAINT files_sha256_check CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    ADD CONSTRAINT files_acquisition_method_check CHECK (acquisition_method IN ('UPLOAD', 'FETCH')),
    ADD CONSTRAINT files_storage_check
        CHECK (num_nonnulls(object_key, content_type, size_bytes, sha256, original_file_name, acquisition_method,
            stored_at, stored_by) = CASE WHEN ingestion_status = 'AWAITING_CONTENT' THEN 0 ELSE 8 END);
