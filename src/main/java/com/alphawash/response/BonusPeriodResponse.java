package com.alphawash.response;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/**
 * @param data nội dung đã lưu; null khi kỳ này chưa từng được lưu
 * @param previousMembers đội ngũ của kỳ đã lưu gần nhất trước đó, làm mặc định cho kỳ mới
 */
public record BonusPeriodResponse(
        String month, JsonNode data, Integer version, Instant savedAt, JsonNode previousMembers) {}
