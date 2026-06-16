ALTER TABLE configs
    ADD COLUMN config JSONB NULL;

CREATE FUNCTION configs_jsonb_deep_merge(target JSONB, patch JSONB)
RETURNS JSONB
LANGUAGE SQL
IMMUTABLE
AS $$
    SELECT CASE
        WHEN target IS NULL THEN patch
        WHEN patch IS NULL THEN target
        WHEN jsonb_typeof(target) = 'object' AND jsonb_typeof(patch) = 'object' THEN COALESCE((
            SELECT jsonb_object_agg(
                COALESCE(target_entries.key, patch_entries.key),
                CASE
                    WHEN target_entries.value IS NULL THEN patch_entries.value
                    WHEN patch_entries.value IS NULL THEN target_entries.value
                    ELSE configs_jsonb_deep_merge(target_entries.value, patch_entries.value)
                END
            )
            FROM jsonb_each(target) AS target_entries
            FULL JOIN jsonb_each(patch) AS patch_entries
                ON target_entries.key = patch_entries.key
        ), '{}'::JSONB)
        ELSE patch
    END;
$$;

UPDATE configs
SET config = configs_jsonb_deep_merge(framework_config, job_config);

DROP FUNCTION configs_jsonb_deep_merge(JSONB, JSONB);

ALTER TABLE configs
    DROP COLUMN framework_config,
    DROP COLUMN job_config;
