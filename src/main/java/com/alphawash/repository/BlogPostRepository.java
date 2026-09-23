package com.alphawash.repository;

import com.alphawash.entity.BlogPost;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BlogPostRepository extends JpaRepository<BlogPost, UUID> {

    @Query(
            value =
                    """
                    SELECT p.* FROM blog_posts p
                    WHERE p.delete_flag = false
                      AND (p.title ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.keyword ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.slug ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.status ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%')
                    ORDER BY COALESCE(p.updated_at, p.generated_at) DESC
                    """,
            countQuery =
                    """
                    SELECT COUNT(*) FROM blog_posts p
                    WHERE p.delete_flag = false
                      AND (p.title ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.keyword ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.slug ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.status ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%')
                    """,
            nativeQuery = true)
    Page<BlogPost> search(@Param("search") String search, Pageable pageable);

    @Query(
            value =
                    """
                    SELECT p.* FROM blog_posts p
                    WHERE p.delete_flag = false
                      AND p.status = 'READY'
                      AND (p.title ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.keyword ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.slug ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%')
                    ORDER BY COALESCE(p.updated_at, p.generated_at) DESC
                    """,
            countQuery =
                    """
                    SELECT COUNT(*) FROM blog_posts p
                    WHERE p.delete_flag = false
                      AND p.status = 'READY'
                      AND (p.title ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.keyword ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%'
                           OR p.slug ILIKE '%' || COALESCE(CAST(:search AS TEXT), '') || '%')
                    """,
            nativeQuery = true)
    Page<BlogPost> searchPublished(@Param("search") String search, Pageable pageable);

    Optional<BlogPost> findByIdAndDeleteFlagFalse(UUID id);

    Optional<BlogPost> findBySlugAndStatusAndDeleteFlagFalse(String slug, String status);

    List<BlogPost> findAllByIdInAndDeleteFlagFalse(List<UUID> ids);
}
