package com.alphawash.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alphawash.appointment.entity.AiAppointment;
import com.alphawash.appointment.repository.AiAppointmentRepository;
import com.alphawash.appointment.request.CreateAppointmentRequest;
import com.alphawash.appointment.service.AiAppointmentService;
import com.alphawash.entity.ServiceCatalog;
import com.alphawash.entity.Service;
import com.alphawash.repository.BrandRepository;
import com.alphawash.repository.CustomerRepository;
import com.alphawash.repository.ModelRepository;
import com.alphawash.repository.OrderRepository;
import com.alphawash.repository.ServiceCatalogRepository;
import com.alphawash.repository.VehicleRepository;
import com.alphawash.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiAppointmentServiceTest {
    @Mock private AiAppointmentRepository appointmentRepository;
    @Mock private ServiceCatalogRepository serviceCatalogRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private ModelRepository modelRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderService orderService;

    @Test
    void createIsIdempotentAndDoesNotCreateAnOperationalOrder() {
        AiAppointmentService service = newService();
        CreateAppointmentRequest request = new CreateAppointmentRequest(
                "Synthetic Customer", "0900000000", "SUV", null, "Exterior wash",
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), "Asia/Bangkok", null, null);
        AiAppointment[] saved = new AiAppointment[1];
        when(appointmentRepository.findByIdempotencyKey("BK-SYN-01"))
                .thenReturn(Optional.empty())
                .thenAnswer(invocation -> Optional.of(saved[0]));
        when(appointmentRepository.saveAndFlush(any(AiAppointment.class))).thenAnswer(invocation -> {
            saved[0] = invocation.getArgument(0);
            return saved[0];
        });

        var first = service.create("BK-SYN-01", request);
        var replay = service.create("BK-SYN-01", request);

        assertNotNull(first.id());
        assertEquals(first.id(), replay.id());
        assertEquals(first.code(), replay.code());
        verify(orderService, never()).createOrder(any());
    }

    @Test
    void modelSuppliedPriceMustNotOverrideCatalogPrice() {
        AiAppointmentService service = newService();
        Service linkedService = Service.builder().code("S-01").serviceName("Exterior wash").build();
        linkedService.setDeleteFlag(false);
        ServiceCatalog catalog = ServiceCatalog.builder()
                .code("SC-01")
                .price(new BigDecimal("100.00"))
                .service(linkedService)
                .build();
        catalog.setDeleteFlag(false);
        when(appointmentRepository.findByIdempotencyKey("BK-SYN-02")).thenReturn(Optional.empty());
        when(serviceCatalogRepository.findByCode("SC-01")).thenReturn(Optional.of(catalog));

        CreateAppointmentRequest request = new CreateAppointmentRequest(
                "Synthetic Customer", "0900000000", "SUV", "SC-01", "Exterior wash",
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), "Asia/Bangkok", new BigDecimal("1.00"), null);

        var failure = org.junit.jupiter.api.Assertions.assertThrows(
                com.alphawash.exception.BusinessException.class,
                () -> service.create("BK-SYN-02", request));
        org.junit.jupiter.api.Assertions.assertTrue(failure.getMessage().contains("estimatedPrice"));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void conversionChecksActualExistingVehicleSize() {
        var id = java.util.UUID.randomUUID();
        var customer = com.alphawash.entity.Customer.builder()
                .id(java.util.UUID.randomUUID()).phone("0900000000").build();
        var brand = com.alphawash.entity.Brand.builder().code("B-01").build();
        var model = com.alphawash.entity.Model.builder().code("M-01")
                .brand(brand).size(com.alphawash.constant.Size.L).build();
        var vehicle = com.alphawash.entity.Vehicle.builder().licensePlate("51A12345")
                .customer(customer).brand(brand).model(model).build();
        var catalog = ServiceCatalog.builder().code("SC-01").price(new BigDecimal("100"))
                .size(com.alphawash.constant.Size.S)
                .service(Service.builder().code("S-01").build()).build();
        customer.setDeleteFlag(false);
        brand.setDeleteFlag(false);
        model.setDeleteFlag(false);
        catalog.setDeleteFlag(false);
        catalog.getService().setDeleteFlag(false);
        var appointment = AiAppointment.builder().id(id).version(1)
                .status(com.alphawash.appointment.entity.AppointmentStatus.CONFIRMED)
                .phone(customer.getPhone()).serviceCatalogCode(catalog.getCode())
                .confirmedPrice(new BigDecimal("100")).build();
        when(appointmentRepository.findByIdForUpdate(id)).thenReturn(Optional.of(appointment));
        when(serviceCatalogRepository.findByCode("SC-01")).thenReturn(Optional.of(catalog));
        when(customerRepository.findByPhone(customer.getPhone())).thenReturn(Optional.of(customer));
        when(vehicleRepository.findByNormalizedLicensePlateAndDeleteFlagFalse("51A12345"))
                .thenReturn(Optional.of(vehicle));

        var failure = org.junit.jupiter.api.Assertions.assertThrows(
                com.alphawash.exception.BusinessException.class,
                () -> newService().convert(id, new com.alphawash.appointment.request.ConvertAppointmentRequest(
                        1, "51A-12345", null, null, "SC-01")));
        org.junit.jupiter.api.Assertions.assertTrue(failure.getMessage().contains("existing vehicle"));
        verify(orderService, never()).createOrder(any());
    }

    private AiAppointmentService newService() {
        return new AiAppointmentService(
                appointmentRepository, serviceCatalogRepository, customerRepository, vehicleRepository,
                brandRepository, modelRepository, orderRepository, orderService, new ObjectMapper().findAndRegisterModules());
    }
}
