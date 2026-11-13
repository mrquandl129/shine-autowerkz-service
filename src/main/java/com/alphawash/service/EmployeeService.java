package com.alphawash.service;

import com.alphawash.dto.EmployeeDto;
import com.alphawash.request.EmployeeRequest;
import java.util.List;

public interface EmployeeService {
    List<EmployeeDto> getAll();

    /** status: "active" (chưa nghỉ việc), "resigned" (đã nghỉ việc), null/khác = tất cả. */
    List<EmployeeDto> getAll(String status);

    EmployeeDto getById(Long id);

    EmployeeDto create(EmployeeRequest request);

    EmployeeDto update(Long id, EmployeeRequest request);

    void delete(Long id);
}
