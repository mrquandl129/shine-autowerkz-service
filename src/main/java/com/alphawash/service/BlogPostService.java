package com.alphawash.service;

import com.alphawash.response.BlogPostResponse;
import com.alphawash.response.PageResponse;
import com.alphawash.response.PublicBlogPostResponse;
import java.util.List;
import java.util.UUID;

public interface BlogPostService {

    PageResponse<BlogPostResponse> list(String search, int page, int size);

    PageResponse<PublicBlogPostResponse> listPublished(String search, int page, int size);

    BlogPostResponse getById(UUID id);

    PublicBlogPostResponse getPublishedBySlug(String slug);

    BlogPostResponse updateStatus(UUID id, String status);

    void delete(UUID id);

    int deleteBulk(List<UUID> ids);
}
