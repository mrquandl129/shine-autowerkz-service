-- ============================================================
-- 09-blog-post.sql
-- Lưu bài viết được sinh từ shine-seoai
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS blog_posts (
    id                    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    keyword               VARCHAR(500) NOT NULL,
    title                 VARCHAR(500) NOT NULL,
    slug                  VARCHAR(500) NOT NULL UNIQUE,
    meta_title            VARCHAR(500),
    meta_description      TEXT,
    excerpt               TEXT,
    content_markdown      TEXT NOT NULL,
    primary_keyword       VARCHAR(500),
    target_audience       TEXT,
    search_intent         TEXT,
    secondary_keywords_json TEXT,
    suggested_images_json TEXT,
    outline_json          TEXT,
    faq_json              TEXT,
    seo_brief_json        TEXT,
    article_json          TEXT,
    quality_json          TEXT,
    status                VARCHAR(30) NOT NULL DEFAULT 'NEEDS_REVIEW',
    seo_score             INTEGER,
    word_count            INTEGER,
    generated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- BaseEntity fields
    delete_flag           BOOLEAN NOT NULL DEFAULT FALSE,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    created_at            TIMESTAMP,
    updated_at            TIMESTAMP,
    exclusive_key         INTEGER DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_blog_posts_keyword ON blog_posts (keyword);
CREATE INDEX IF NOT EXISTS idx_blog_posts_status ON blog_posts (status);
CREATE INDEX IF NOT EXISTS idx_blog_posts_generated_at ON blog_posts (generated_at DESC);
CREATE INDEX IF NOT EXISTS idx_blog_posts_active ON blog_posts (delete_flag);
