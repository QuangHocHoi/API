package com.phonestore.service;

import com.phonestore.dto.common.PageResponse;
import com.phonestore.dto.order.*;
import com.phonestore.entity.*;
import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.entity.enums.ProductStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ForbiddenException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.*;
import com.phonestore.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderHistoryRepository orderHistoryRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    @Transactional
    public OrderDetailResponse placeOrder(PlaceOrderRequest request) {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        Customer customer = customerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng"));
        Cart cart = cartRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new BadRequestException("Giỏ hàng đang trống"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Giỏ hàng đang trống");
        }

        List<Long> sortedProductIds = cart.getItems().stream()
                .map(item -> item.getProduct().getId())
                .distinct()
                .sorted()
                .toList();

        Map<Long, Product> lockedProducts = productRepository.findAllByIdInForUpdate(sortedProductIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setCustomer(customer);
        order.setOrderDate(now);
        order.setStatus(OrderStatus.CHO_XAC_NHAN);
        order.setReceiverName(request.getReceiverName().trim());
        order.setReceiverPhone(request.getReceiverPhone().trim());
        order.setShippingAddress(request.getShippingAddress().trim());
        order.setPaymentMethod(request.getPaymentMethod());
        order.setNote(request.getNote());

        long totalAmount = 0L;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cart.getItems()) {
            Product product = lockedProducts.get(cartItem.getProduct().getId());
            if (product == null) {
                throw new ResourceNotFoundException("Không tìm thấy sản phẩm trong giỏ hàng");
            }
            if (product.getStatus() != ProductStatus.DANG_BAN) {
                throw new BadRequestException("Sản phẩm '" + product.getName() + "' đã ngừng bán");
            }
            if (product.getStock() < cartItem.getQuantity()) {
                throw new BadRequestException("Sản phẩm '" + product.getName() + "' không đủ tồn kho");
            }

            product.setStock(product.getStock() - cartItem.getQuantity());

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(product.getPrice());
            orderItems.add(orderItem);

            totalAmount += product.getPrice() * cartItem.getQuantity();
        }

        order.setTotalAmount(totalAmount);
        order.setItems(orderItems);
        Order savedOrder = orderRepository.save(order);

        OrderHistory history = new OrderHistory();
        history.setOrder(savedOrder);
        history.setOldStatus(null);
        history.setNewStatus(OrderStatus.CHO_XAC_NHAN);
        history.setTime(now);
        history.setPerformedBy(account);
        history.setNote(StringUtils.hasText(request.getNote()) ? request.getNote().trim() : "Đặt hàng");
        orderHistoryRepository.save(history);

        cart.getItems().clear();
        cartRepository.save(cart);

        return toDetailResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerOrderSummaryResponse> getMyOrders(OrderStatus status, int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Long accountId = SecurityUtils.getCurrentAccountId();
        Customer customer = customerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng"));

        Page<Order> orderPage = status == null
                ? orderRepository.findByCustomerId(customer.getId(), pageable)
                : orderRepository.findByCustomerIdAndStatus(customer.getId(), status, pageable);

        return PageResponse.from(orderPage.map(o -> new CustomerOrderSummaryResponse(
                o.getId(),
                o.getOrderDate(),
                o.getTotalAmount(),
                o.getStatus()
        )));
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(Long orderId) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với id = " + orderId));
        checkOrderAccess(order);
        return toDetailResponse(order);
    }

    @Transactional
    public OrderStatusResponse cancelOrderByCustomer(Long orderId, OrderCancelRequest request) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với id = " + orderId));

        Long accountId = SecurityUtils.getCurrentAccountId();
        if (!order.getCustomer().getAccount().getId().equals(accountId)) {
            throw new ForbiddenException("Bạn không có quyền hủy đơn hàng của người khác");
        }
        if (order.getStatus() != OrderStatus.CHO_XAC_NHAN) {
            throw new BadRequestException("Chỉ có thể hủy đơn hàng ở trạng thái CHO_XAC_NHAN");
        }

        restoreStock(order);
        order.setStatus(OrderStatus.HUY);
        orderRepository.save(order);

        Account actor = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        String note = (request != null && StringUtils.hasText(request.getNote()))
                ? request.getNote().trim()
                : "Khách hàng hủy đơn";

        recordHistory(order, OrderStatus.CHO_XAC_NHAN, OrderStatus.HUY, actor, note);
        return new OrderStatusResponse(order.getId(), OrderStatus.HUY);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminOrderSummaryResponse> getAllOrders(OrderStatus status, int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<Order> orderPage = status == null
                ? orderRepository.findAllBy(pageable)
                : orderRepository.findByStatus(status, pageable);

        return PageResponse.from(orderPage.map(o -> new AdminOrderSummaryResponse(
                o.getId(),
                o.getCustomer().getFullName(),
                o.getOrderDate(),
                o.getTotalAmount(),
                o.getStatus()
        )));
    }

    @Transactional
    public OrderStatusResponse updateOrderStatusByAdmin(Long orderId, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với id = " + orderId));

        OrderStatus oldStatus = order.getStatus();
        OrderStatus newStatus = request.getStatus();

        if (!isValidAdminTransition(oldStatus, newStatus)) {
            throw new BadRequestException("Không thể chuyển trạng thái đơn hàng từ " + oldStatus + " sang " + newStatus);
        }

        if (newStatus == OrderStatus.HUY) {
            restoreStock(order);
        }

        order.setStatus(newStatus);
        orderRepository.save(order);

        Account admin = accountRepository.findById(SecurityUtils.getCurrentAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        recordHistory(order, oldStatus, newStatus, admin,
                StringUtils.hasText(request.getNote()) ? request.getNote().trim() : null);

        return new OrderStatusResponse(order.getId(), newStatus);
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getOrderHistory(Long orderId) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng với id = " + orderId));
        checkOrderAccess(order);

        return orderHistoryRepository.findByOrderIdOrderByTimeAscIdAsc(orderId).stream()
                .map(h -> new OrderHistoryResponse(
                        h.getOldStatus(),
                        h.getNewStatus(),
                        h.getTime(),
                        h.getPerformedBy().getUsername(),
                        h.getNote()
                ))
                .toList();
    }

    private void restoreStock(Order order) {
        List<Long> sortedProductIds = order.getItems().stream()
                .map(item -> item.getProduct().getId())
                .distinct()
                .sorted()
                .toList();
        if (sortedProductIds.isEmpty()) {
            return;
        }
        Map<Long, Product> lockedProducts = productRepository.findAllByIdInForUpdate(sortedProductIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (OrderItem item : order.getItems()) {
            Product product = lockedProducts.get(item.getProduct().getId());
            if (product != null) {
                product.setStock(product.getStock() + item.getQuantity());
            }
        }
    }

    private void recordHistory(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus,
            Account performedBy,
            String note
    ) {
        OrderHistory history = new OrderHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setTime(LocalDateTime.now());
        history.setPerformedBy(performedBy);
        history.setNote(note);
        orderHistoryRepository.save(history);
    }

    private boolean isValidAdminTransition(OrderStatus current, OrderStatus target) {
        if (current == null || target == null || current == target) {
            return false;
        }
        return switch (current) {
            case CHO_XAC_NHAN -> target == OrderStatus.DA_XAC_NHAN || target == OrderStatus.HUY;
            case DA_XAC_NHAN -> target == OrderStatus.DANG_GIAO || target == OrderStatus.HUY;
            case DANG_GIAO -> target == OrderStatus.HOAN_THANH;
            case HOAN_THANH, HUY -> false;
        };
    }

    private void checkOrderAccess(Order order) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        Long currentAccountId = SecurityUtils.getCurrentAccountId();
        if (!order.getCustomer().getAccount().getId().equals(currentAccountId)) {
            throw new ForbiddenException("Bạn không có quyền xem đơn hàng của người khác");
        }
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("Tham số phân trang không hợp lệ (page >= 0, 1 <= size <= 100)");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate").and(Sort.by(Sort.Direction.DESC, "id")));
    }

    private OrderDetailResponse toDetailResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPrice()
                ))
                .toList();

        return new OrderDetailResponse(
                order.getId(),
                order.getOrderDate(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getPaymentMethod(),
                order.getNote(),
                itemResponses
        );
    }
}
