package com.alphawash.service.impl;

import com.alphawash.constant.PurchaseOrderStatus;
import com.alphawash.dto.PurchaseOrderDto;
import com.alphawash.dto.PurchaseOrderItemDto;
import com.alphawash.entity.Product;
import com.alphawash.entity.PurchaseOrder;
import com.alphawash.entity.PurchaseOrderItem;
import com.alphawash.entity.Supplier;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.ProductRepository;
import com.alphawash.repository.PurchaseOrderItemRepository;
import com.alphawash.repository.PurchaseOrderRepository;
import com.alphawash.repository.SupplierRepository;
import com.alphawash.request.PurchaseOrderItemRequest;
import com.alphawash.request.PurchaseOrderReceiveRequest;
import com.alphawash.request.PurchaseOrderRequest;
import com.alphawash.service.InventoryService;
import com.alphawash.service.PurchaseOrderService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository repository;
    private final PurchaseOrderItemRepository itemRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;

    @Override
    public List<PurchaseOrderDto> getAll() {
        return repository.findByDeleteFlagFalseOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public PurchaseOrderDto getByCode(String code) {
        return repository.findByCodeAndDeleteFlagFalse(code).map(this::toDto).orElse(null);
    }

    @Override
    @Transactional
    public PurchaseOrderDto create(PurchaseOrderRequest request) {
        Supplier supplier =
                supplierRepository.findByCode(request.getSupplierCode()).orElse(null);

        PurchaseOrder po = new PurchaseOrder();
        po.setCode(generateCode());
        po.setSupplier(supplier);
        po.setPurchaseDate(request.getPurchaseDate() != null ? request.getPurchaseDate() : LocalDateTime.now());
        po.setInvoiceNumber(request.getInvoiceNumber());
        po.setStatus(PurchaseOrderStatus.DRAFT);
        po.setNotes(request.getNotes());

        BigDecimal totalAmount = BigDecimal.ZERO;
        PurchaseOrder savedPo = repository.save(po);

        if (request.getItems() != null) {
            for (PurchaseOrderItemRequest itemReq : request.getItems()) {
                Product product =
                        productRepository.findByCode(itemReq.getProductCode()).orElse(null);
                if (product == null || Boolean.TRUE.equals(product.getDeleteFlag())) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST, "Sản phẩm không tồn tại: " + itemReq.getProductCode());
                }
                BigDecimal totalCost = itemReq.getUnitCost().multiply(BigDecimal.valueOf(itemReq.getQuantity()));

                PurchaseOrderItem item = new PurchaseOrderItem();
                item.setPurchaseOrder(savedPo);
                item.setProduct(product);
                item.setQuantity(itemReq.getQuantity());
                item.setUnitCost(itemReq.getUnitCost());
                item.setTotalCost(totalCost);
                item.setReceivedQuantity(0);
                itemRepository.save(item);

                totalAmount = totalAmount.add(totalCost);
            }
        }

        savedPo.setTotalAmount(totalAmount);
        return toDto(repository.save(savedPo));
    }

    @Override
    @Transactional
    public PurchaseOrderDto update(String code, PurchaseOrderRequest request) {
        return repository
                .findByCode(code)
                .map(po -> {
                    if (request.getSupplierCode() != null) {
                        Supplier supplier = supplierRepository
                                .findByCode(request.getSupplierCode())
                                .orElse(null);
                        po.setSupplier(supplier);
                    }
                    if (request.getPurchaseDate() != null) po.setPurchaseDate(request.getPurchaseDate());
                    if (request.getInvoiceNumber() != null) po.setInvoiceNumber(request.getInvoiceNumber());
                    if (request.getNotes() != null) po.setNotes(request.getNotes());
                    if (request.getStatus() != null) po.setStatus(PurchaseOrderStatus.valueOf(request.getStatus()));
                    return toDto(repository.save(po));
                })
                .orElse(null);
    }

    @Override
    @Transactional
    public PurchaseOrderDto receive(String code, PurchaseOrderReceiveRequest request) {
        PurchaseOrder po = repository
                .findByCodeAndDeleteFlagFalse(code)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu nhập: " + code));
        if (po.getStatus() == PurchaseOrderStatus.CANCELLED || po.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "Phiếu nhập không thể nhận thêm hàng ở trạng thái hiện tại");
        }
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Danh sách hàng nhận không được rỗng");
        }

        List<PurchaseOrderItem> items = itemRepository.findByPurchaseOrder_CodeAndDeleteFlagFalse(code);
        Set<String> receivedCodes = new HashSet<>();

        for (PurchaseOrderReceiveRequest.ReceiveItem receiveItem : request.getItems()) {
            if (receiveItem == null
                    || receiveItem.getProductCode() == null
                    || receiveItem.getProductCode().isBlank()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Mã sản phẩm nhận không được để trống");
            }
            if (receiveItem.getReceivedQuantity() == null || receiveItem.getReceivedQuantity() <= 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Số lượng nhận phải lớn hơn 0");
            }
            if (!receivedCodes.add(receiveItem.getProductCode())) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "Sản phẩm nhận bị lặp: " + receiveItem.getProductCode());
            }
            PurchaseOrderItem poItem = items.stream()
                    .filter(i ->
                            i.getProduct() != null && i.getProduct().getCode().equals(receiveItem.getProductCode()))
                    .findFirst()
                    .orElse(null);

            if (poItem == null) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "Sản phẩm không thuộc phiếu nhập: " + receiveItem.getProductCode());
            }

            int currentReceived = poItem.getReceivedQuantity() != null ? poItem.getReceivedQuantity() : 0;
            long newReceivedLong = (long) currentReceived + receiveItem.getReceivedQuantity();
            if (newReceivedLong > poItem.getQuantity()) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "Số lượng nhận vượt số lượng đặt: " + receiveItem.getProductCode());
            }
            poItem.setReceivedQuantity((int) newReceivedLong);
            itemRepository.save(poItem);

            inventoryService.addStock(receiveItem.getProductCode(), receiveItem.getReceivedQuantity(), po.getCode());
        }

        boolean allReceived = !items.isEmpty()
                && items.stream()
                        .allMatch(item -> item.getReceivedQuantity() != null
                                && item.getQuantity() != null
                                && item.getReceivedQuantity() >= item.getQuantity());
        po.setStatus(allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIAL_RECEIVED);
        return toDto(repository.save(po));
    }

    @Override
    @Transactional
    public void cancel(String code) {
        repository.findByCode(code).ifPresent(po -> {
            po.setStatus(PurchaseOrderStatus.CANCELLED);
            repository.save(po);
        });
    }

    private String generateCode() {
        String datePrefix = "PO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMyyyy"));
        long count = repository.countByCodeStartingWith(datePrefix);
        return String.format("%s-%03d", datePrefix, count + 1);
    }

    private PurchaseOrderDto toDto(PurchaseOrder entity) {
        List<PurchaseOrderItemDto> items =
                itemRepository.findByPurchaseOrder_CodeAndDeleteFlagFalse(entity.getCode()).stream()
                        .map(item -> PurchaseOrderItemDto.builder()
                                .id(item.getId())
                                .productCode(
                                        item.getProduct() != null
                                                ? item.getProduct().getCode()
                                                : null)
                                .productName(
                                        item.getProduct() != null
                                                ? item.getProduct().getProductName()
                                                : null)
                                .quantity(item.getQuantity())
                                .unitCost(item.getUnitCost())
                                .totalCost(item.getTotalCost())
                                .receivedQuantity(item.getReceivedQuantity())
                                .build())
                        .toList();

        return PurchaseOrderDto.builder()
                .id(entity.getId())
                .code(entity.getCode())
                .supplierCode(
                        entity.getSupplier() != null ? entity.getSupplier().getCode() : null)
                .supplierName(
                        entity.getSupplier() != null ? entity.getSupplier().getSupplierName() : null)
                .purchaseDate(entity.getPurchaseDate())
                .invoiceNumber(entity.getInvoiceNumber())
                .totalAmount(entity.getTotalAmount())
                .status(entity.getStatus() != null ? entity.getStatus().name() : null)
                .notes(entity.getNotes())
                .items(items)
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .exclusiveKey(entity.getExclusiveKey())
                .build();
    }
}
