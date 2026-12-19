package com.alphawash.endpoint;

import static com.alphawash.constant.Constant.API_BLOG;

import com.alphawash.request.BlogStatusRequest;
import com.alphawash.response.ApiResponse;
import com.alphawash.response.BlogPostResponse;
import com.alphawash.response.PageResponse;
import com.alphawash.response.PublicBlogPostResponse;
import com.alphawash.service.BlogPostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_BLOG)
@RequiredArgsConstructor
@Tag(name = "Blog", description = "Quản lý bài viết SEO")
public class BlogPostController {

    private final BlogPostService blogPostService;

    @Operation(summary = "Danh sách bài viết đã xuất bản cho website public")
    @GetMapping("/public")
    public ResponseEntity<ApiResponse<PageResponse<PublicBlogPostResponse>>> publicList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(blogPostService.listPublished(search, page, size)));
    }

    @Operation(summary = "Chi tiết bài viết public theo slug")
    @GetMapping("/public/{slug}")
    public ResponseEntity<ApiResponse<PublicBlogPostResponse>> publicGetBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success(blogPostService.getPublishedBySlug(slug)));
    }

    @Operation(summary = "Danh sách bài viết, tìm kiếm và phân trang")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BlogPostResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(blogPostService.list(search, page, size)));
    }

    @Operation(summary = "Chi tiết bài viết")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BlogPostResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(blogPostService.getById(id)));
    }

    @Operation(summary = "Duyệt hoặc đưa bài viết về bản nháp")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<BlogPostResponse>> updateStatus(
            @PathVariable UUID id, @RequestBody BlogStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Đã cập nhật trạng thái bài viết", blogPostService.updateStatus(id, request.status())));
    }

    @Operation(summary = "Xóa một bài viết")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        blogPostService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa bài viết", null));
    }

    @Operation(summary = "Xóa hàng loạt bài viết")
    @DeleteMapping("/bulk")
    public ResponseEntity<ApiResponse<Integer>> deleteBulk(@RequestBody List<UUID> ids) {
        return ResponseEntity.ok(ApiResponse.success("Đã xóa các bài viết được chọn", blogPostService.deleteBulk(ids)));
    }
}
