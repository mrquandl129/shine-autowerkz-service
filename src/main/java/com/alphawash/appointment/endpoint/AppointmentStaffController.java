package com.alphawash.appointment.endpoint;

import com.alphawash.appointment.request.CancelAppointmentRequest;
import com.alphawash.appointment.request.ConfirmAppointmentRequest;
import com.alphawash.appointment.request.ConvertAppointmentRequest;
import com.alphawash.appointment.response.AppointmentResponse;
import com.alphawash.appointment.service.AiAppointmentService;
import com.alphawash.response.ApiResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','STAFF')")
public class AppointmentStaffController {
    private final AiAppointmentService appointmentService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.list()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AppointmentResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.get(id)));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirm(
            @PathVariable UUID id, @RequestBody ConfirmAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.confirm(id, request)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(
            @PathVariable UUID id, @RequestBody CancelAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.cancel(id, request)));
    }

    @PostMapping("/{id}/convert")
    public ResponseEntity<ApiResponse<AppointmentResponse>> convert(
            @PathVariable UUID id, @RequestBody ConvertAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.convert(id, request)));
    }
}
