package com.alphawash.service.impl;

import com.alphawash.entity.BlogPost;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BlogPostRepository;
import com.alphawash.response.BlogPostResponse;
import com.alphawash.response.PageResponse;
import com.alphawash.response.PublicBlogPostResponse;
import com.alphawash.service.BlogPostService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BlogPostServiceImpl implements BlogPostService {

    private static final int MAX_PAGE_SIZE = 100;
    private final BlogPostRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<BlogPostResponse> list(String search, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        Page<BlogPost> result = repository.search(normalizedSearch, PageRequest.of(safePage, safeSize));
        return PageResponse.<BlogPostResponse>builder()
                .content(result.getContent().stream()
                        .map(post -> toResponse(post, false))
                        .toList())
                .page(safePage)
                .size(safeSize)
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Override
    public PageResponse<PublicBlogPostResponse> listPublished(String search, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        Page<BlogPost> result = repository.searchPublished(normalizedSearch, PageRequest.of(safePage, safeSize));
        return PageResponse.<PublicBlogPostResponse>builder()
                .content(
                        result.getContent().stream().map(this::toPublicResponse).toList())
                .page(safePage)
                .size(safeSize)
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    @Override
    public BlogPostResponse getById(UUID id) {
        return toResponse(findOrThrow(id), true);
    }

    @Override
    public PublicBlogPostResponse getPublishedBySlug(String slug) {
        String normalizedSlug = slug == null ? "" : slug.trim();
        BlogPost post = repository
                .findBySlugAndStatusAndDeleteFlagFalse(normalizedSlug, "READY")
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bài viết: " + slug));
        return toPublicResponse(post);
    }

    @Override
    @Transactional
    public BlogPostResponse updateStatus(UUID id, String status) {
        if (!"READY".equals(status) && !"NEEDS_REVIEW".equals(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Trạng thái phải là READY hoặc NEEDS_REVIEW");
        }
        BlogPost post = findOrThrow(id);
        post.setStatus(status);
        return toResponse(repository.save(post), true);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        BlogPost post = findOrThrow(id);
        post.setDeleteFlag(true);
        repository.save(post);
    }

    @Override
    @Transactional
    public int deleteBulk(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Danh sách bài viết cần xóa không được rỗng");
        }
        List<BlogPost> posts = repository.findAllByIdInAndDeleteFlagFalse(ids);
        posts.forEach(post -> post.setDeleteFlag(true));
        repository.saveAll(posts);
        return posts.size();
    }

    private BlogPost findOrThrow(UUID id) {
        return repository
                .findByIdAndDeleteFlagFalse(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bài viết: " + id));
    }

    private BlogPostResponse toResponse(BlogPost post, boolean includeContent) {
        return BlogPostResponse.builder()
                .id(post.getId())
                .keyword(post.getKeyword())
                .title(post.getTitle())
                .slug(post.getSlug())
                .metaTitle(post.getMetaTitle())
                .metaDescription(post.getMetaDescription())
                .excerpt(post.getExcerpt())
                .contentMarkdown(includeContent ? post.getContentMarkdown() : null)
                .primaryKeyword(post.getPrimaryKeyword())
                .targetAudience(post.getTargetAudience())
                .searchIntent(post.getSearchIntent())
                .secondaryKeywordsJson(includeContent ? post.getSecondaryKeywordsJson() : null)
                .suggestedImagesJson(includeContent ? post.getSuggestedImagesJson() : null)
                .outlineJson(includeContent ? post.getOutlineJson() : null)
                .faqJson(includeContent ? post.getFaqJson() : null)
                .seoBriefJson(includeContent ? post.getSeoBriefJson() : null)
                .articleJson(includeContent ? post.getArticleJson() : null)
                .qualityJson(includeContent ? post.getQualityJson() : null)
                .status(post.getStatus())
                .seoScore(post.getSeoScore())
                .wordCount(post.getWordCount())
                .createdBy(post.getCreatedBy())
                .generatedAt(post.getGeneratedAt())
                .createdAt(post.getCreatedAt())
                .build();
    }

    private PublicBlogPostResponse toPublicResponse(BlogPost post) {
        List<String> tags = readStringArray(post.getSecondaryKeywordsJson());
        List<String> suggestedImages = readStringArray(post.getSuggestedImagesJson());
        String category = readCategory(post.getSeoBriefJson());
        int readTime = Math.max(1, (int) Math.ceil((post.getWordCount() == null ? 0 : post.getWordCount()) / 200.0));
        String authorName = post.getCreatedBy();
        if (authorName == null || authorName.isBlank() || "shine-seoai".equalsIgnoreCase(authorName)) {
            authorName = "Shine Autowerkz Team";
        }

        return PublicBlogPostResponse.builder()
                .id(post.getId())
                .slug(post.getSlug())
                .title(post.getTitle())
                .description(post.getMetaDescription())
                .tagline(post.getExcerpt())
                .metaTitle(post.getMetaTitle())
                .metaDescription(post.getMetaDescription())
                .excerpt(post.getExcerpt())
                .contentMarkdown(post.getContentMarkdown())
                .primaryKeyword(post.getPrimaryKeyword())
                .category(category)
                .tags(tags)
                .coverImage(readCoverImage(suggestedImages))
                .wordCount(post.getWordCount())
                .readTime(readTime)
                .publishedAt(post.getUpdatedAt() == null ? post.getGeneratedAt() : post.getUpdatedAt())
                .published(true)
                .authorName(authorName)
                .build();
    }

    private List<String> readStringArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private String readCategory(String seoBriefJson) {
        if (seoBriefJson != null && !seoBriefJson.isBlank()) {
            try {
                JsonNode root = objectMapper.readTree(seoBriefJson);
                String category = root.path("category").asText("").trim();
                if (!category.isBlank()) {
                    return category;
                }
            } catch (Exception ignored) {
                // Older generated rows may not contain a category.
            }
        }
        return "tips";
    }

    private String readCoverImage(List<String> suggestedImages) {
        return suggestedImages.stream()
                .filter(image -> image.startsWith("https://") || image.startsWith("http://") || image.startsWith("/"))
                .findFirst()
                .orElse(null);
    }
}
