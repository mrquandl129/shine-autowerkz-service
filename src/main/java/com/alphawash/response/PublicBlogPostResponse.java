package com.alphawash.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Public, read-only blog contract. Internal SEO/quality JSON is intentionally omitted. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicBlogPostResponse {
    private UUID id;
    private String slug;
    private String title;
    private String description;
    private String tagline;
    private String metaTitle;
    private String metaDescription;
    private String excerpt;
    private String contentMarkdown;
    private String primaryKeyword;
    private String category;
    private List<String> tags;
    private String coverImage;
    private Integer wordCount;
    private Integer readTime;
    private LocalDateTime publishedAt;
    private boolean published;
    private String authorName;
}
