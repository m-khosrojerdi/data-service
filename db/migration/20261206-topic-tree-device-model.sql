-- Moves the topic-tree device-model assignment out of data_history.topic_tree.
-- The script is idempotent and must be executed by the deployment before the new
-- data-service version starts (or immediately after it, before the old column is
-- dropped). Hibernate ddl-auto=update creates the new table/sequence but does not
-- drop the old column or index.

CREATE SEQUENCE IF NOT EXISTS data_history.topic_tree_device_model_id_seq;

CREATE TABLE IF NOT EXISTS data_history.topic_tree_device_model (
    id bigint NOT NULL DEFAULT nextval('data_history.topic_tree_device_model_id_seq'),
    topic_tree_id bigint NOT NULL,
    device_model_id bigint NOT NULL,
    CONSTRAINT pk_topic_tree_device_model PRIMARY KEY (id),
    CONSTRAINT uk_topic_tree_device_model_topic_tree UNIQUE (topic_tree_id),
    CONSTRAINT fk_topic_tree_device_model_topic_tree
        FOREIGN KEY (topic_tree_id) REFERENCES data_history.topic_tree (id)
);

CREATE INDEX IF NOT EXISTS idx_topic_tree_device_model_model
    ON data_history.topic_tree_device_model (device_model_id);

-- Backfill only real tag leaves: {deviceTypeName}/data/{tag}.
INSERT INTO data_history.topic_tree_device_model (topic_tree_id, device_model_id)
SELECT tt.id, tt.device_model_id
FROM data_history.topic_tree tt
WHERE tt.device_model_id IS NOT NULL
  AND array_length(string_to_array(tt.path, '/'), 1) = 3
  AND NOT EXISTS (
      SELECT 1
      FROM data_history.topic_tree_device_model a
      WHERE a.topic_tree_id = tt.id
  );

DROP INDEX IF EXISTS data_history.idx_topic_tree_device_model;
ALTER TABLE data_history.topic_tree DROP COLUMN IF EXISTS device_model_id;
