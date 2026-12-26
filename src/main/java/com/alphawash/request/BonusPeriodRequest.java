package com.alphawash.request;

import com.fasterxml.jackson.databind.JsonNode;

/** @param version phiên bản đang sửa; null khi kỳ này chưa từng được lưu */
public record BonusPeriodRequest(JsonNode data, Integer version) {}
