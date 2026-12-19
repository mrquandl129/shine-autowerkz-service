-- Khách hàng chỉ liên hệ qua Zalo (có thể không có số điện thoại).
-- Re-runnable; dữ liệu hiện có không đổi.
BEGIN;

ALTER TABLE customer ADD COLUMN IF NOT EXISTS zalo_name    VARCHAR(150);
ALTER TABLE customer ADD COLUMN IF NOT EXISTS zalo_contact VARCHAR(255);

-- phone vẫn UNIQUE nhưng được phép NULL (PostgreSQL cho nhiều dòng NULL).
ALTER TABLE customer ALTER COLUMN phone DROP NOT NULL;

-- Chuỗi rỗng sẽ đụng ràng buộc UNIQUE khi có 2 khách không SĐT → đổi thành NULL.
UPDATE customer SET phone = NULL WHERE phone IS NOT NULL AND btrim(phone) = '';

CREATE INDEX IF NOT EXISTS idx_customer_zalo_name ON customer (lower(zalo_name));

COMMIT;
