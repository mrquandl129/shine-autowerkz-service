# Shine Autowerkz Server Database

Database được đóng gói và chạy độc lập với backend Java. Thay đổi SQL hoặc
khởi động lại PostgreSQL không yêu cầu build/restart backend Java.

## Build image

Chạy tại thư mục gốc của repository:

```bash
docker build -t shine-autowerkz-server-db:local ./database
```

## Start database

Set `POSTGRES_PASSWORD` to a strong local value before running the container. The password is supplied at runtime and is not baked into the image.

```bash
docker run -d \
  --name shine-autowerkz-server-db \
  --restart unless-stopped \
  -p 5432:5432 \
  -v alphawash-pgdata:/var/lib/postgresql/data \
  -e POSTGRES_PASSWORD="$POSTGRES_PASSWORD" \
  shine-autowerkz-server-db:local
```

Backend Java chạy trên máy host có thể dùng mặc định:

```text
jdbc:postgresql://localhost:5432/alphawash_db_v3
```

Kiểm tra database:

```bash
docker ps
docker exec -it shine-autowerkz-server-db pg_isready -U postgres -d alphawash_db_v3
```

## Apply SQL patch cho database đang tồn tại

Các file trong `/docker-entrypoint-initdb.d` chỉ tự động chạy khi volume còn
rỗng. Khi sửa hoặc thêm patch cho database đang chạy, chạy file đó trực tiếp:

```bash
docker exec -i shine-autowerkz-server-db \
  psql -U postgres -d alphawash_db_v3 \
  < database/init-db/09-blog-post.sql
```

Chỉ chạy lại các script đã thiết kế idempotent. Với thay đổi schema mới, nên
thêm một file patch riêng ở cuối thứ tự tên file thay vì chạy lại toàn bộ
schema/data từ đầu.

## Stop và xóa container

```bash
docker stop shine-autowerkz-server-db
docker rm shine-autowerkz-server-db
```

Không xóa volume `alphawash-pgdata` nếu chưa có backup. Xóa volume sẽ xóa dữ
liệu database hiện tại.
