-- Extends the allowed values of data_history.topic_tree.operator with the aggregation functions of
-- data_history.fnc_get_aggr_data, so a client can save/update a tag with an aggregation instead of an
-- arithmetic symbol:
--   + - * /   arithmetic symbols
--   avg min max sum count last delta stddev   aggregation functions (stored lowercase)
--
-- The previous constraint chk_topic_tree_operator only allowed the four arithmetic symbols and rejected
-- "avg" even after data-service accepted it, so the constraint is dropped and recreated with the extended
-- list. The script is idempotent and can be executed before or after the new data-service version starts.
-- Hibernate ddl-auto=update adds the column but does not generate or update this check constraint.
--
-- The aggregation names are compared in lowercase as well, so a row written by hand in uppercase (AVG)
-- stays valid; data-service always stores the lowercase symbol.

ALTER TABLE data_history.topic_tree ADD COLUMN IF NOT EXISTS operator varchar(255);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'chk_topic_tree_operator'
          AND conrelid = 'data_history.topic_tree'::regclass
    ) THEN
        ALTER TABLE data_history.topic_tree DROP CONSTRAINT chk_topic_tree_operator;
    END IF;

    -- A NULL value passes the check: the column is optional on the tag.
    ALTER TABLE data_history.topic_tree
        ADD CONSTRAINT chk_topic_tree_operator CHECK (
            operator IN ('+', '-', '*', '/')
            OR lower(operator) IN ('avg', 'min', 'max', 'sum', 'count', 'last', 'delta', 'stddev')
        );
END $$;
