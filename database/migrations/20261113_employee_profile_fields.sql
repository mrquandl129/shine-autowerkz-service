-- Employee management: chức vụ, loại hình, email, ngày nghỉ việc, link hồ sơ Drive.
-- Re-runnable; existing rows keep their data (new columns start NULL).
BEGIN;

ALTER TABLE employee ADD COLUMN IF NOT EXISTS position        VARCHAR(50);
ALTER TABLE employee ADD COLUMN IF NOT EXISTS employment_type VARCHAR(30);
ALTER TABLE employee ADD COLUMN IF NOT EXISTS email           VARCHAR(150);
ALTER TABLE employee ADD COLUMN IF NOT EXISTS resign_date     DATE;
ALTER TABLE employee ADD COLUMN IF NOT EXISTS profile_url     VARCHAR(500);

-- Nhân viên chưa có trạng thái được coi là đang làm việc.
UPDATE employee SET work_status = 'Working' WHERE work_status IS NULL OR work_status = '';

COMMIT;
