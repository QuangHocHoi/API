package com.phonestore.service;

import com.phonestore.dto.order.*;
import com.phonestore.entity.*;
import com.phonestore.entity.enums.AccountStatus;
import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.entity.enums.PaymentMethod;
import com.phonestore.entity.enums.ProductStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ForbiddenException;
import com.phonestore.repository.*;
import com.phonestore.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderHistoryRepository orderHistoryRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Account customerAccount;
    private Account adminAccount;
    private Customer customer;
    private Product product;
    private Cart cart;

    @BeforeEach
    void setUp() {
        customerAccount = new Account();
        customerAccount.setId(10L);
        customerAccount.setUsername("cust1");
        customerAccount.setPassword("123456");
        customerAccount.setEmail("cust1@gmail.com");
        customerAccount.setStatus(AccountStatus.HOAT_DONG);
        customerAccount.setRole(new Role(1L, "CUSTOMER"));

        adminAccount = new Account();
        adminAccount.setId(1L);
        adminAccount.setUsername("admin");
        adminAccount.setPassword("123456");
        adminAccount.setEmail("admin@phonestore.vn");
        adminAccount.setStatus(AccountStatus.HOAT_DONG);
        adminAccount.setRole(new Role(2L, "ADMIN"));

        customer = new Customer();
        customer.setId(5L);
        customer.setAccount(customerAccount);
        customer.setFullName("Nguyễn Văn A");

        product = new Product();
        product.setId(100L);
        product.setName("iPhone 15");
        product.setPrice(20_000_000L);
        product.setStock(10);
        product.setStatus(ProductStatus.DANG_BAN);

        cart = new Cart();
        cart.setId(7L);
        cart.setCustomer(customer);

        CartItem cartItem = new CartItem();
        cartItem.setId(1L);
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cart.getItems().add(cartItem);

        authenticateAs(customerAccount);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(Account account) {
        CustomUserDetails details = new CustomUserDetails(account);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities())
        );
    }

    @Test
    void placeOrder_deductsStockClearsCartAndSavesHistory() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(customerAccount));
        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(5L)).thenReturn(Optional.of(cart));
        when(productRepository.findAllByIdInForUpdate(anyCollection())).thenReturn(List.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(101L);
            return o;
        });

        PlaceOrderRequest req = new PlaceOrderRequest();
        req.setReceiverName("Nguyễn Văn A");
        req.setReceiverPhone("0912345678");
        req.setShippingAddress("Hà Nội");
        req.setPaymentMethod(PaymentMethod.COD);
        req.setNote("Giao sáng");

        OrderDetailResponse response = orderService.placeOrder(req);

        assertEquals(101L, response.getId());
        assertEquals(OrderStatus.CHO_XAC_NHAN, response.getStatus());
        assertEquals(40_000_000L, response.getTotalAmount());
        assertEquals(8, product.getStock());
        assertTrue(cart.getItems().isEmpty());
        verify(orderHistoryRepository).save(any(OrderHistory.class));
    }

    @Test
    void placeOrder_throwsBadRequestWhenStockInsufficient() {
        product.setStock(1);
        when(accountRepository.findById(10L)).thenReturn(Optional.of(customerAccount));
        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(5L)).thenReturn(Optional.of(cart));
        when(productRepository.findAllByIdInForUpdate(anyCollection())).thenReturn(List.of(product));

        PlaceOrderRequest req = new PlaceOrderRequest();
        req.setReceiverName("Nguyễn Văn A");
        req.setReceiverPhone("0912345678");
        req.setShippingAddress("Hà Nội");
        req.setPaymentMethod(PaymentMethod.COD);

        assertThrows(BadRequestException.class, () -> orderService.placeOrder(req));
        assertEquals(1, product.getStock());
    }

    @Test
    void cancelOrderByCustomer_restoresStockWhenPending() {
        Order order = createSampleOrder(OrderStatus.CHO_XAC_NHAN, 2);
        product.setStock(8);

        when(orderRepository.findDetailById(101L)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdInForUpdate(anyCollection())).thenReturn(List.of(product));
        when(accountRepository.findById(10L)).thenReturn(Optional.of(customerAccount));

        OrderCancelRequest req = new OrderCancelRequest();
        req.setNote("Đặt nhầm");

        OrderStatusResponse resp = orderService.cancelOrderByCustomer(101L, req);

        assertEquals(OrderStatus.HUY, resp.getStatus());
        assertEquals(10, product.getStock());
        verify(orderHistoryRepository).save(any(OrderHistory.class));
    }

    @Test
    void cancelOrderByCustomer_throwsForbiddenForOtherCustomer() {
        Order order = createSampleOrder(OrderStatus.CHO_XAC_NHAN, 2);
        Account otherAccount = new Account();
        otherAccount.setId(99L);
        otherAccount.setUsername("other");
        otherAccount.setPassword("123456");
        otherAccount.setRole(new Role(1L, "CUSTOMER"));
        otherAccount.setStatus(AccountStatus.HOAT_DONG);
        authenticateAs(otherAccount);

        when(orderRepository.findDetailById(101L)).thenReturn(Optional.of(order));

        assertThrows(ForbiddenException.class, () -> orderService.cancelOrderByCustomer(101L, null));
    }

    @Test
    void updateOrderStatusByAdmin_rejectsCancelWhenShippingAndAllowsCancelWhenConfirmed() {
        authenticateAs(adminAccount);

        Order confirmedOrder = createSampleOrder(OrderStatus.DA_XAC_NHAN, 2);
        product.setStock(8);
        when(orderRepository.findDetailById(101L)).thenReturn(Optional.of(confirmedOrder));
        when(productRepository.findAllByIdInForUpdate(anyCollection())).thenReturn(List.of(product));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(adminAccount));

        UpdateOrderStatusRequest cancelReq = new UpdateOrderStatusRequest();
        cancelReq.setStatus(OrderStatus.HUY);
        cancelReq.setNote("Hết hàng");

        OrderStatusResponse resp = orderService.updateOrderStatusByAdmin(101L, cancelReq);
        assertEquals(OrderStatus.HUY, resp.getStatus());
        assertEquals(10, product.getStock());

        Order shippingOrder = createSampleOrder(OrderStatus.DANG_GIAO, 2);
        when(orderRepository.findDetailById(102L)).thenReturn(Optional.of(shippingOrder));
        assertThrows(BadRequestException.class, () -> orderService.updateOrderStatusByAdmin(102L, cancelReq));
    }

    private Order createSampleOrder(OrderStatus status, int quantity) {
        Order order = new Order();
        order.setId(101L);
        order.setCustomer(customer);
        order.setStatus(status);
        order.setTotalAmount(product.getPrice() * quantity);
        OrderItem item = new OrderItem();
        item.setId(1L);
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setUnitPrice(product.getPrice());
        order.setItems(List.of(item));
        return order;
    }
}
