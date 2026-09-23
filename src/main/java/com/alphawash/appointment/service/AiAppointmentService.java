package com.alphawash.appointment.service;

import com.alphawash.appointment.entity.AiAppointment;
import com.alphawash.appointment.entity.AppointmentStatus;
import com.alphawash.appointment.repository.AiAppointmentRepository;
import com.alphawash.appointment.request.CancelAppointmentRequest;
import com.alphawash.appointment.request.ConfirmAppointmentRequest;
import com.alphawash.appointment.request.ConvertAppointmentRequest;
import com.alphawash.appointment.request.CreateAppointmentRequest;
import com.alphawash.appointment.response.AppointmentResponse;
import com.alphawash.appointment.response.CatalogResponse;
import com.alphawash.entity.Brand;
import com.alphawash.entity.Customer;
import com.alphawash.entity.Model;
import com.alphawash.entity.Order;
import com.alphawash.entity.ServiceCatalog;
import com.alphawash.entity.Vehicle;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BrandRepository;
import com.alphawash.repository.CustomerRepository;
import com.alphawash.repository.ModelRepository;
import com.alphawash.repository.OrderRepository;
import com.alphawash.repository.ServiceCatalogRepository;
import com.alphawash.repository.VehicleRepository;
import com.alphawash.request.OrderCreateRequest;
import com.alphawash.service.OrderService;
import com.alphawash.util.LicensePlateUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AiAppointmentService {
    private static final String TIMEZONE = "Asia/Bangkok";
    private static final ZoneId ZONE = ZoneId.of(TIMEZONE);
    private static final int MAX_SCHEDULE_DAYS = 365;

    private final AiAppointmentRepository appointmentRepository;
    private final ServiceCatalogRepository serviceCatalogRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final BrandRepository brandRepository;
    private final ModelRepository modelRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @Transactional
    public AppointmentResponse create(String idempotencyKey, CreateAppointmentRequest request) {
        String key = requireText(idempotencyKey, "Idempotency-Key", 200);
        CreateAppointmentRequest cleanRequest = validateCreate(request);
        String payloadHash = hash(cleanRequest);

        // PostgreSQL advisory lock closes the find-then-insert race while the
        // unique index remains the durable safety net.
        appointmentRepository.lockIdempotencyKey(key);
        var existing = appointmentRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            if (!existing.get().getPayloadHash().equals(payloadHash)) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "Idempotency-Key was already used with another payload");
            }
            return AppointmentResponse.from(existing.get());
        }

        validateSchedule(cleanRequest.requestedDate(), cleanRequest.requestedTime());
        ServiceCatalog catalog = validateCatalog(cleanRequest.serviceCatalogCode());
        BigDecimal estimatedPrice = catalog == null ? null : catalog.getPrice();
        if (cleanRequest.estimatedPrice() != null
                && (estimatedPrice == null || cleanRequest.estimatedPrice().compareTo(estimatedPrice) != 0)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "estimatedPrice does not match the active service catalog");
        }

        UUID id = UUID.randomUUID();
        AiAppointment appointment = AiAppointment.builder()
                .id(id)
                .code("APT-" + id.toString().substring(0, 12).toUpperCase())
                .idempotencyKey(key)
                .payloadHash(payloadHash)
                .status(AppointmentStatus.PENDING_CONFIRMATION)
                .customerName(cleanRequest.customerName())
                .phone(cleanRequest.phone())
                .vehicleDescription(cleanRequest.vehicleDescription())
                .serviceCatalogCode(cleanRequest.serviceCatalogCode())
                .requestedService(cleanRequest.requestedService())
                .requestedDate(cleanRequest.requestedDate())
                .requestedTime(cleanRequest.requestedTime())
                .timezone(TIMEZONE)
                .estimatedPrice(estimatedPrice)
                .note(cleanRequest.note())
                .build();
        return AppointmentResponse.from(appointmentRepository.saveAndFlush(appointment));
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getByIdempotencyKey(String key) {
        AiAppointment appointment = appointmentRepository
                .findByIdempotencyKey(key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Appointment not found"));
        return AppointmentResponse.from(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list() {
        return appointmentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(UUID id) {
        return AppointmentResponse.from(find(id));
    }

    @Transactional
    public AppointmentResponse confirm(UUID id, ConfirmAppointmentRequest request) {
        AiAppointment appointment = lock(id);
        checkVersion(appointment, request == null ? null : request.version());
        if (appointment.getStatus() != AppointmentStatus.PENDING_CONFIRMATION) {
            throw new BusinessException(HttpStatus.CONFLICT, "Only pending appointments can be confirmed");
        }
        if (request == null || request.requestedDate() == null || request.requestedTime() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Confirmed date and time are required");
        }
        validateSchedule(request.requestedDate(), request.requestedTime());
        requireMoney(request.confirmedPrice(), "confirmedPrice");
        validateCatalog(appointment.getServiceCatalogCode());
        appointment.setRequestedDate(request.requestedDate());
        appointment.setRequestedTime(request.requestedTime());
        appointment.setConfirmedPrice(request.confirmedPrice());
        appointment.setConfirmedBy(currentUsername());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return AppointmentResponse.from(appointmentRepository.saveAndFlush(appointment));
    }

    @Transactional
    public AppointmentResponse cancel(UUID id, CancelAppointmentRequest request) {
        AiAppointment appointment = lock(id);
        checkVersion(appointment, request == null ? null : request.version());
        if (appointment.getStatus() == AppointmentStatus.CONVERTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "A converted appointment cannot be cancelled");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) return AppointmentResponse.from(appointment);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return AppointmentResponse.from(appointmentRepository.saveAndFlush(appointment));
    }

    @Transactional
    public AppointmentResponse convert(UUID id, ConvertAppointmentRequest request) {
        AiAppointment appointment = lock(id);
        // A retry after the order commit is idempotent even when the caller
        // still has the pre-conversion version.
        if (appointment.getStatus() == AppointmentStatus.CONVERTED) return AppointmentResponse.from(appointment);
        checkVersion(appointment, request == null ? null : request.version());
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Only confirmed appointments can be converted");
        }
        if (request == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Conversion data is required");
        String plate = normalizePlate(request.licensePlate());
        String catalogCode = resolveCatalogCode(appointment, request.serviceCatalogCode());
        ServiceCatalog catalog = validateCatalog(catalogCode);
        requireMoney(appointment.getConfirmedPrice(), "confirmedPrice");

        Brand brand = request.brandCode() == null || request.brandCode().isBlank()
                ? null
                : brandRepository
                        .findByCode(request.brandCode().trim())
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Brand does not exist"));
        Model model = request.modelCode() == null || request.modelCode().isBlank()
                ? null
                : modelRepository
                        .findByCode(request.modelCode().trim())
                        .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Model does not exist"));
        if (brand != null && !Boolean.FALSE.equals(brand.getDeleteFlag())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Brand is unavailable");
        }
        if (model != null && !Boolean.FALSE.equals(model.getDeleteFlag())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Model is unavailable");
        }
        if (brand != null
                && model != null
                && (model.getBrand() == null
                        || !brand.getCode().equals(model.getBrand().getCode()))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Model does not belong to brand");
        }
        if (model != null && model.getSize() != null && catalog.getSize() != null
                && model.getSize() != catalog.getSize()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Service catalog size does not match vehicle model size");
        }

        appointmentRepository.lockIdempotencyKey("customer:" + appointment.getPhone());
        Customer customer = customerRepository.findByPhone(appointment.getPhone()).orElse(null);
        if (customer != null && !Boolean.FALSE.equals(customer.getDeleteFlag())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Customer is archived and must be resolved by staff");
        }
        if (customer == null) {
            customer = customerRepository.save(Customer.builder()
                    .customerName(appointment.getCustomerName())
                    .phone(appointment.getPhone())
                    .build());
        }
        appointmentRepository.lockIdempotencyKey("vehicle:" + plate);
        Vehicle vehicle = vehicleRepository
                .findByNormalizedLicensePlateAndDeleteFlagFalse(plate)
                .orElse(null);
        if (vehicle != null
                && vehicle.getCustomer() != null
                && !vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "License plate belongs to another customer");
        }
        if (vehicle == null) {
            if (brand == null || model == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Brand and model are required for a new vehicle");
            }
            vehicle = Vehicle.builder()
                    .customer(customer)
                    .licensePlate(plate)
                    .normalizedLicensePlate(plate)
                    .brand(brand)
                    .model(model)
                    .note(appointment.getVehicleDescription())
                    .build();
            vehicleRepository.save(vehicle);
        } else {
            if (vehicle.getCustomer() == null) vehicle.setCustomer(customer);
            if (vehicle.getBrand() == null && brand != null) vehicle.setBrand(brand);
            if (vehicle.getModel() == null && model != null) vehicle.setModel(model);
            if (vehicle.getBrand() == null || vehicle.getModel() == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Brand and model are required for this vehicle");
            }
            vehicleRepository.save(vehicle);
        }

        if (!Boolean.FALSE.equals(vehicle.getBrand().getDeleteFlag())
                || !Boolean.FALSE.equals(vehicle.getModel().getDeleteFlag())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Vehicle brand or model is unavailable");
        }
        if (vehicle.getModel().getSize() != null && catalog.getSize() != null
                && vehicle.getModel().getSize() != catalog.getSize()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Service catalog size does not match the existing vehicle");
        }
        String plateForOrder = vehicle.getLicensePlate();
        BigDecimal catalogPrice = catalog.getPrice();
        boolean adjusted = appointment.getConfirmedPrice().compareTo(catalogPrice) != 0;
        OrderCreateRequest.ServiceCreateRequest serviceRequest = new OrderCreateRequest.ServiceCreateRequest(
                catalogCode,
                adjusted ? appointment.getConfirmedPrice() : null,
                adjusted,
                adjusted ? "Manager confirmed appointment price" : null,
                1);
        LocalDateTime now = LocalDateTime.now(ZONE);
        OrderCreateRequest.OrderDetailRequest detail = new OrderCreateRequest.OrderDetailRequest(
                List.of(),
                List.of(serviceRequest),
                List.of(),
                "PENDING",
                appointment.getNote(),
                plateForOrder,
                vehicle.getBrand().getCode(),
                vehicle.getModel().getCode(),
                null,
                appointment.getVehicleDescription());
        OrderCreateRequest orderRequest = new OrderCreateRequest(
                customer.getId(),
                plateForOrder,
                vehicle.getBrand().getCode(),
                vehicle.getModel().getCode(),
                null,
                appointment.getVehicleDescription(),
                now,
                now.toLocalTime(),
                null,
                "CASH",
                "PENDING",
                null,
                null,
                null,
                appointment.getConfirmedPrice(),
                "AI appointment " + appointment.getCode(),
                List.of(detail));
        appointmentRepository.lockIdempotencyKey("order:" + now.toLocalDate());
        UUID orderId = orderService.createOrder(orderRequest);
        Order order = orderRepository
                .findById(orderId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Created order could not be read"));
        appointment.setOrderId(order.getId());
        appointment.setOrderCode(order.getCode());
        appointment.setStatus(AppointmentStatus.CONVERTED);
        return AppointmentResponse.from(appointmentRepository.saveAndFlush(appointment));
    }

    @Transactional(readOnly = true)
    public List<CatalogResponse> catalog() {
        return serviceCatalogRepository.findAllActiveWithService().stream()
                .map(CatalogResponse::from)
                .toList();
    }

    private AiAppointment find(UUID id) {
        return appointmentRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    private AiAppointment lock(UUID id) {
        return appointmentRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    private void checkVersion(AiAppointment appointment, Integer expected) {
        if (expected == null || !expected.equals(appointment.getVersion())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Appointment version is stale");
        }
    }

    private CreateAppointmentRequest validateCreate(CreateAppointmentRequest request) {
        if (request == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Appointment data is required");
        String customerName = requireText(request.customerName(), "customerName", 100);
        String phone = requireText(request.phone(), "phone", 10);
        if (!phone.matches("[0-9]{8,10}")) throw new BusinessException(HttpStatus.BAD_REQUEST, "phone is invalid");
        String vehicle = requireText(request.vehicleDescription(), "vehicleDescription", 255);
        String service = requireText(request.requestedService(), "requestedService", 255);
        if (request.requestedDate() == null || request.requestedTime() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "requestedDate and requestedTime are required");
        }
        if (request.timezone() == null || !TIMEZONE.equals(request.timezone())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "timezone must be Asia/Bangkok");
        }
        if (request.note() != null && request.note().length() > 2000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "note is too long");
        }
        return new CreateAppointmentRequest(
                customerName,
                phone,
                vehicle,
                blankToNull(request.serviceCatalogCode()),
                service,
                request.requestedDate(),
                request.requestedTime(),
                TIMEZONE,
                request.estimatedPrice(),
                request.note());
    }

    private void validateSchedule(LocalDate date, LocalTime time) {
        if (time.getSecond() != 0 || time.getNano() != 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "time must use HH:mm");
        }
        LocalDate today = LocalDate.now(ZONE);
        if (date.isBefore(today) || date.isAfter(today.plusDays(MAX_SCHEDULE_DAYS))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "requestedDate is outside the allowed window");
        }
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now(ZONE))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "requestedDate and requestedTime must be in the future");
        }
    }

    private ServiceCatalog validateCatalog(String code) {
        if (code == null) return null;
        ServiceCatalog catalog = serviceCatalogRepository
                .findByCode(code)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "Service catalog does not exist"));
        if (!Boolean.FALSE.equals(catalog.getDeleteFlag())
                || catalog.getService() == null
                || !Boolean.FALSE.equals(catalog.getService().getDeleteFlag())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Service catalog is unavailable");
        }
        if (catalog.getPrice() == null || catalog.getPrice().signum() < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Service catalog price is invalid");
        }
        return catalog;
    }

    private String resolveCatalogCode(AiAppointment appointment, String requestedCode) {
        String code = blankToNull(requestedCode);
        if (appointment.getServiceCatalogCode() != null
                && code != null
                && !appointment.getServiceCatalogCode().equals(code)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Conversion catalog differs from appointment catalog");
        }
        code = code == null ? appointment.getServiceCatalogCode() : code;
        if (code == null)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "A service catalog is required for conversion");
        return code;
    }

    private String normalizePlate(String value) {
        String plate = LicensePlateUtil.normalize(requireText(value, "licensePlate", 20));
        if (plate.length() > 8 || plate.isBlank() || !plate.matches("[A-Z0-9]+")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "licensePlate is invalid");
        }
        return plate;
    }

    private String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, field + " is required and must be at most " + maxLength + " characters");
        }
        return value.trim();
    }

    private void requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.scale() > 2) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, field + " must be a non-negative amount with at most 2 decimals");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String hash(Object value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(objectMapper.writeValueAsBytes(value));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (JsonProcessingException | java.security.NoSuchAlgorithmException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not hash appointment payload");
        }
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "staff" : authentication.getName();
    }
}
