package com.alphawash.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Bảng chia thưởng dịch vụ lớn của một kỳ (26 tháng trước – 25 tháng này). */
@Entity
@Table(name = "bonus_period")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BonusPeriod extends BaseEntity {
    /** yyyy-MM */
    @Id
    @Column(name = "month", length = 7)
    private String month;

    /** JSON do màn hình thưởng ghi: chỉnh sửa từng xe, đội ngũ, hệ số và kết quả lúc lưu. */
    @Column(name = "data", columnDefinition = "TEXT", nullable = false)
    private String data;
}
