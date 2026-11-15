package com.alphawash.request;

/**
 * Sửa thông tin xe từ trang Quản lý xe. Không có biển số: biển số không được đổi ở đây.
 * null = giữ nguyên; chuỗi rỗng (imageUrl, note) = xoá.
 */
public record VehicleInfoUpdateRequest(String brandCode, String modelCode, String imageUrl, String note) {}
