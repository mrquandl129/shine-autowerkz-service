package com.alphawash.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "blog_posts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlogPost extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "keyword", nullable = false, length = 500)
    private String keyword;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "slug", nullable = false, unique = true, length = 500)
    private String slug;

    @Column(name = "meta_title", length = 500)
    private String metaTitle;

    @Column(name = "meta_description", columnDefinition = "TEXT")
    private String metaDescription;

    @Column(name = "excerpt", columnDefinition = "TEXT")
    private String excerpt;

    @Column(name = "content_markdown", nullable = false, columnDefinition = "TEXT")
    private String contentMarkdown;

    @Column(name = "primary_keyword", length = 500)
    private String primaryKeyword;

    @Column(name = "target_audience", columnDefinition = "TEXT")
    private String targetAudience;

    @Column(name = "search_intent", columnDefinition = "TEXT")
    private String searchIntent;

    @Column(name = "secondary_keywords_json", columnDefinition = "TEXT")
    private String secondaryKeywordsJson;

    @Column(name = "suggested_images_json", columnDefinition = "TEXT")
    private String suggestedImagesJson;

    @Column(name = "outline_json", columnDefinition = "TEXT")
    private String outlineJson;

    @Column(name = "faq_json", columnDefinition = "TEXT")
    private String faqJson;

    @Column(name = "seo_brief_json", columnDefinition = "TEXT")
    private String seoBriefJson;

    @Column(name = "article_json", columnDefinition = "TEXT")
    private String articleJson;

    @Column(name = "quality_json", columnDefinition = "TEXT")
    private String qualityJson;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "seo_score")
    private Integer seoScore;

    @Column(name = "word_count")
    private Integer wordCount;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;
}
