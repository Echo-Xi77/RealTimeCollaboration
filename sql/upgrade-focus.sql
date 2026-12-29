-- Run against the existing collab database before deploying the new JAR.
SET @add_plan = IF(
  EXISTS(SELECT 1 FROM information_schema.columns
         WHERE table_schema = DATABASE() AND table_name = 'focus_record' AND column_name = 'plan_minutes'),
  'SELECT 1',
  'ALTER TABLE focus_record ADD COLUMN plan_minutes INT NULL AFTER end_time'
);
PREPARE add_plan FROM @add_plan;
EXECUTE add_plan;
DEALLOCATE PREPARE add_plan;
UPDATE focus_record SET plan_minutes = 25 WHERE plan_minutes IS NULL AND end_time IS NULL;
