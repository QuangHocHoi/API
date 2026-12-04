package com.phonestore.service;

import com.phonestore.dto.cart.AddToCartRequest;
import com.phonestore.dto.cart.CartResponse;
import com.phonestore.dto.cart.UpdateCartItemRequest;
import com.phonestore.entity.*;
import com.phonestore.entity.enums.AccountStatus;
import com.phonestore.entity.enums.ProductStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.CartRepository;
import com.phonestore.repository.CustomerRepository;
import com.phonestore.repository.ProductRepository;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CartService cartService;

    private Customer customer;
    private Cart cart;
    private Product product;

    @BeforeEach
    void setUp() {
        Account account = new Account();
        account.setId(10L);
        account.setUsername("customer1");
        account.setPassword("123456");
        account.setEmail("c1@gmail.com");
        account.setStatus(AccountStatus.HOAT_DONG);
        account.setRole(new Role(1L, "CUSTOMER"));

        CustomUserDetails principal = new CustomUserDetails(account);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        customer = new Customer();
        customer.setId(1L);
        customer.setAccount(account);
        customer.setFullName("Customer One");

        cart = new Cart();
        cart.setId(5L);
        cart.setCustomer(customer);

        product = new Product();
        product.setId(100L);
        product.setName("iPhone 15");
        product.setPrice(20_000_000L);
        product.setStock(5);
        product.setStatus(ProductStatus.DANG_BAN);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addItem_mergesQuantityWhenProductAlreadyInCart() {
        CartItem existing = new CartItem();
        existing.setId(1L);
        existing.setCart(cart);
        existing.setProduct(product);
        existing.setQuantity(2);
        cart.getItems().add(existing);

        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(cartRepository.saveAndFlush(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        AddToCartRequest req = new AddToCartRequest();
        req.setProductId(100L);
        req.setQuantity(2);

        CartResponse response = cartService.addItem(req);
        assertEquals(1, response.getItems().size());
        assertEquals(4, response.getItems().get(0).getQuantity());
        assertEquals(80_000_000L, response.getTotalAmount());
    }

    @Test
    void addItem_throwsBadRequestWhenExceedingStock() {
        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        AddToCartRequest req = new AddToCartRequest();
        req.setProductId(100L);
        req.setQuantity(6);

        assertThrows(BadRequestException.class, () -> cartService.addItem(req));
    }

    @Test
    void addItem_throwsBadRequestWhenProductStoppedSelling() {
        product.setStatus(ProductStatus.NGUNG_BAN);
        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        AddToCartRequest req = new AddToCartRequest();
        req.setProductId(100L);
        req.setQuantity(1);

        assertThrows(BadRequestException.class, () -> cartService.addItem(req));
    }

    @Test
    void updateItem_throwsNotFoundWhenItemNotInCart() {
        when(customerRepository.findByAccountId(10L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));

        UpdateCartItemRequest req = new UpdateCartItemRequest();
        req.setQuantity(2);

        assertThrows(ResourceNotFoundException.class, () -> cartService.updateItem(999L, req));
    }
}
