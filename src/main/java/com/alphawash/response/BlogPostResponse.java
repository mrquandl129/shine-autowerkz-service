package com.alphawash.response;

import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlogPostResponse {
    private UUID id;
    private String keyword;
    private String title;
    private String slug;
    private String metaTitle;
    private String metaDescription;
    private String excerpt;
    private String contentMarkdown;
    private String primaryKeyword;
    private String targetAudience;
    private String searchIntent;
    private String secondaryKeywordsJson;
    private String suggestedImagesJson;
    private String outlineJson;
    private String faqJson;
    private String seoBriefJson;
    private String articleJson;
    private String qualityJson;
    private String status;
    private Integer seoScore;
    private Integer wordCount;
    private String createdBy;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
}
