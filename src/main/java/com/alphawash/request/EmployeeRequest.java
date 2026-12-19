package com.alphawash.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EmployeeRequest(
        @Size(max = 100, message = "Tên nhân viên không được vượt quá 100 ký tự") String name,
        @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại không hợp lệ") String phone,
        String bankName,
        @Pattern(regexp = "^(\\d{6,20})?$", message = "Số tài khoản ngân hàng không hợp lệ (6-20 chữ số)")
                String bankAccount,
        @Past(message = "Ngày sinh phải nhỏ hơn ngày hiện tại") LocalDate dateOfBirth,
        @Pattern(regexp = "^(\\d{12})?$", message = "Số căn cước công dân phải gồm đúng 12 chữ số")
                String identityNumber,
        @PastOrPresent(message = "Ngày vào làm không được lớn hơn ngày hiện tại") LocalDate joinDate,
        @Pattern(regexp = "^(Working|OnLeave|Resigned)?$", message = "Trạng thái làm việc không hợp lệ")
                String workStatus,
        @Pattern(
                        regexp =
                                "^(DIRECTOR|MANAGER|ASSISTANT|TECHNICIAN|SENIOR_TECHNICIAN|RECEPTIONIST|ACCOUNTANT|MARKETING|INTERN|OTHER)?$",
                        message = "Chức vụ không hợp lệ")
                String position,
        @Pattern(regexp = "^(FULL_TIME|PROBATION|PART_TIME|INTERN)?$", message = "Loại hình làm việc không hợp lệ")
                String employmentType,
        @Email(message = "Email không hợp lệ") @Size(max = 150, message = "Email không được vượt quá 150 ký tự")
                String email,
        LocalDate resignDate,
        @Size(max = 500, message = "Link hồ sơ không được vượt quá 500 ký tự")
                @Pattern(regexp = "^(https?://.*)?$", message = "Link hồ sơ phải bắt đầu bằng http:// hoặc https://")
                String profileUrl,
        String note) {}
