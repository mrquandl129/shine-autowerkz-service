package com.alphawash.appointment.endpoint;

import com.alphawash.appointment.request.CreateAppointmentRequest;
import com.alphawash.appointment.response.AppointmentResponse;
import com.alphawash.appointment.response.CatalogResponse;
import com.alphawash.appointment.service.AiAppointmentService;
import com.alphawash.integration.AiIntegrationTokenService;
import com.alphawash.response.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiAppointmentIntegrationController {
    private final AiAppointmentService appointmentService;
    private final AiIntegrationTokenService tokenService;

    @PostMapping("/appointments")
    public ResponseEntity<ApiResponse<AppointmentResponse>> create(
            @RequestHeader(value = "X-AI-Token", required = false) String token,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestBody CreateAppointmentRequest request) {
        tokenService.requireValid(token);
        return ResponseEntity.ok(ApiResponse.success(appointmentService.create(key, request)));
    }

    @GetMapping("/appointments/by-key/{key}")
    public ResponseEntity<ApiResponse<AppointmentResponse>> byKey(
            @RequestHeader(value = "X-AI-Token", required = false) String token,
            @org.springframework.web.bind.annotation.PathVariable String key) {
        tokenService.requireValid(token);
        return ResponseEntity.ok(ApiResponse.success(appointmentService.getByIdempotencyKey(key)));
    }

    @GetMapping("/catalog")
    public ResponseEntity<ApiResponse<List<CatalogResponse>>> catalog(
            @RequestHeader(value = "X-AI-Token", required = false) String token) {
        tokenService.requireValid(token);
        return ResponseEntity.ok(ApiResponse.success(appointmentService.catalog()));
    }
}
