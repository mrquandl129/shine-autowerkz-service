package com.alphawash.service.impl;

import com.alphawash.constant.ErrorConst;
import com.alphawash.converter.EmployeeConverter;
import com.alphawash.dto.EmployeeDto;
import com.alphawash.entity.Employee;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.EmployeeRepository;
import com.alphawash.request.EmployeeRequest;
import com.alphawash.service.EmployeeService;
import com.alphawash.util.ObjectUtils;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    public static final String STATUS_WORKING = "Working";
    public static final String STATUS_RESIGNED = "Resigned";

    /** status filter: "active" = chưa nghỉ việc, "resigned" = đã nghỉ việc, còn lại = tất cả. */
    public static final String FILTER_ACTIVE = "active";

    public static final String FILTER_RESIGNED = "resigned";

    private final EmployeeRepository employeeRepository;
    private final EmployeeConverter employeeConverter;

    @Override
    public List<EmployeeDto> getAll() {
        return getAll(null);
    }

    @Override
    public List<EmployeeDto> getAll(String status) {
        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(e -> !Boolean.TRUE.equals(e.getDeleteFlag()))
                .filter(e -> matchesStatus(e, status))
                .sorted(Comparator.comparing((Employee e) -> isResigned(e) ? 1 : 0)
                        .thenComparing(Employee::getJoinDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Employee::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        return employeeConverter.toDto(employees);
    }

    private static boolean isResigned(Employee employee) {
        return STATUS_RESIGNED.equals(employee.getWorkStatus());
    }

    private static boolean matchesStatus(Employee employee, String status) {
        if (status == null || status.isBlank()) return true;
        if (FILTER_ACTIVE.equalsIgnoreCase(status)) return !isResigned(employee);
        if (FILTER_RESIGNED.equalsIgnoreCase(status)) return isResigned(employee);
        return true;
    }

    @Override
    public EmployeeDto getById(Long id) {
        return employeeRepository.findById(id).map(employeeConverter::toDto).orElse(null);
    }

    @Override
    @Transactional
    public EmployeeDto create(EmployeeRequest request) {
        if (isBlank(request.name())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Tên nhân viên là bắt buộc");
        }
        if (isBlank(request.phone())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Số điện thoại là bắt buộc");
        }
        String phone = request.phone().trim();
        String identityNumber = blankToNull(request.identityNumber());
        if (employeeRepository.existsByPhone(phone)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Số điện thoại đã tồn tại");
        }
        if (identityNumber != null && employeeRepository.existsByIdentityNumber(identityNumber)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Số căn cước công dân đã tồn tại");
        }

        String workStatus = blankToNull(request.workStatus()) != null ? request.workStatus() : STATUS_WORKING;
        Employee employee = Employee.builder()
                .name(request.name().trim())
                .phone(phone)
                .bankName(blankToNull(request.bankName()))
                .bankAccount(blankToNull(request.bankAccount()))
                .dateOfBirth(request.dateOfBirth())
                .identityNumber(identityNumber)
                .joinDate(request.joinDate())
                .workStatus(workStatus)
                .position(blankToNull(request.position()))
                .employmentType(blankToNull(request.employmentType()))
                .email(blankToNull(request.email()))
                .resignDate(request.resignDate())
                .profileUrl(blankToNull(request.profileUrl()))
                .note(blankToNull(request.note()))
                .build();
        applyResignRules(employee);
        return employeeConverter.toDto(employeeRepository.save(employee));
    }

    @Override
    @Transactional
    public EmployeeDto update(Long id, EmployeeRequest request) {
        var employee = employeeRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorConst.E004.formatted(id)));

        if (request.name() != null && request.name().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Tên nhân viên là bắt buộc");
        }
        if (request.phone() != null && request.phone().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Số điện thoại là bắt buộc");
        }
        if (!isBlank(request.phone())
                && employeeRepository.existsDuplicatePhone(request.phone().trim(), id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Số điện thoại đã tồn tại");
        }
        if (!isBlank(request.identityNumber())
                && employeeRepository.existsByIdentityNumberAndIdNot(
                        request.identityNumber().trim(), id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Số căn cước công dân đã tồn tại");
        }

        // String rỗng = xoá giá trị; null = giữ nguyên (ObjectUtils.setIfNotNull).
        ObjectUtils.setIfNotNull(trim(request.name()), employee::setName);
        ObjectUtils.setIfNotNull(trim(request.phone()), employee::setPhone);
        ObjectUtils.setIfNotNull(trim(request.bankName()), employee::setBankName);
        ObjectUtils.setIfNotNull(trim(request.bankAccount()), employee::setBankAccount);
        ObjectUtils.setIfNotNull(request.dateOfBirth(), employee::setDateOfBirth);
        ObjectUtils.setIfNotNull(trim(request.identityNumber()), employee::setIdentityNumber);
        ObjectUtils.setIfNotNull(request.joinDate(), employee::setJoinDate);
        ObjectUtils.setIfNotNull(trim(request.workStatus()), employee::setWorkStatus);
        ObjectUtils.setIfNotNull(trim(request.position()), employee::setPosition);
        ObjectUtils.setIfNotNull(trim(request.employmentType()), employee::setEmploymentType);
        ObjectUtils.setIfNotNull(trim(request.email()), employee::setEmail);
        ObjectUtils.setIfNotNull(request.resignDate(), employee::setResignDate);
        ObjectUtils.setIfNotNull(trim(request.profileUrl()), employee::setProfileUrl);
        ObjectUtils.setIfNotNull(request.note(), employee::setNote);
        if (employee.getWorkStatus() == null) {
            employee.setWorkStatus(STATUS_WORKING);
        }
        applyResignRules(employee);
        return employeeConverter.toDto(employeeRepository.save(employee));
    }

    /**
     * Nghỉ việc → bắt buộc có ngày nghỉ (mặc định hôm nay), không trước ngày vào làm.
     * Quay lại làm việc → xoá ngày nghỉ việc.
     */
    private static void applyResignRules(Employee employee) {
        if (!isResigned(employee)) {
            employee.setResignDate(null);
            return;
        }
        if (employee.getResignDate() == null) {
            employee.setResignDate(LocalDate.now());
        }
        if (employee.getJoinDate() != null && employee.getResignDate().isBefore(employee.getJoinDate())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Ngày nghỉ việc không được trước ngày vào làm");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        try {
            employeeRepository.deleteById(id);
        } catch (Exception e) {
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete employee: " + e.getMessage());
        }
    }
}
