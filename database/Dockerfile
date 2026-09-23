FROM postgres:alpine3.21

ENV POSTGRES_USER=postgres \
    POSTGRES_DB=alphawash_db_v3 \
    TZ=Asia/Ho_Chi_Minh

# PostgreSQL executes these files in lexical order on the first initialization
# of an empty data directory.
COPY init-db/ /docker-entrypoint-initdb.d/

HEALTHCHECK --interval=5s --timeout=5s --retries=5 \
    CMD pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"

EXPOSE 5432
