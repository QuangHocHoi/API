package com.phonestore.service;

import com.phonestore.dto.cart.AddToCartRequest;
import com.phonestore.dto.cart.CartItemResponse;
import com.phonestore.dto.cart.CartResponse;
import com.phonestore.dto.cart.UpdateCartItemRequest;
import com.phonestore.dto.common.MessageResponse;
import com.phonestore.entity.Cart;
import com.phonestore.entity.CartItem;
import com.phonestore.entity.Customer;
import com.phonestore.entity.Product;
import com.phonestore.entity.enums.ProductStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.CartRepository;
import com.phonestore.repository.CustomerRepository;
import com.phonestore.repository.ProductRepository;
import com.phonestore.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    @Transactional
    public CartResponse getMyCart() {
        Cart cart = getOrCreateCurrentCart();
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(AddToCartRequest request) {
        Cart cart = getOrCreateCurrentCart();
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + request.getProductId()));

        if (product.getStatus() != ProductStatus.DANG_BAN) {
            throw new BadRequestException("Sản phẩm đã ngừng bán");
        }

        CartItem existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        int newQuantity = (existingItem != null ? existingItem.getQuantity() : 0) + request.getQuantity();
        if (newQuantity > product.getStock()) {
            throw new BadRequestException("Số lượng vượt quá tồn kho");
        }

        if (existingItem != null) {
            existingItem.setQuantity(newQuantity);
        } else {
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setProduct(product);
            newItem.setQuantity(newQuantity);
            cart.getItems().add(newItem);
        }

        Cart savedCart = cartRepository.saveAndFlush(cart);
        return toCartResponse(savedCart);
    }

    @Transactional
    public CartResponse updateItem(Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCurrentCart();
        CartItem item = cart.getItems().stream()
                .filter(ci -> ci.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm này trong giỏ hàng"));

        Product product = item.getProduct();
        if (product.getStatus() != ProductStatus.DANG_BAN) {
            throw new BadRequestException("Sản phẩm đã ngừng bán");
        }
        if (request.getQuantity() > product.getStock()) {
            throw new BadRequestException("Số lượng vượt quá tồn kho");
        }

        item.setQuantity(request.getQuantity());
        Cart savedCart = cartRepository.saveAndFlush(cart);
        return toCartResponse(savedCart);
    }

    @Transactional
    public CartResponse removeItem(Long itemId) {
        Cart cart = getOrCreateCurrentCart();
        CartItem item = cart.getItems().stream()
                .filter(ci -> ci.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm này trong giỏ hàng"));

        cart.getItems().remove(item);
        Cart savedCart = cartRepository.saveAndFlush(cart);
        return toCartResponse(savedCart);
    }

    @Transactional
    public MessageResponse clearCart() {
        Cart cart = getOrCreateCurrentCart();
        cart.getItems().clear();
        cartRepository.saveAndFlush(cart);
        return new MessageResponse("Đã xóa toàn bộ giỏ hàng");
    }

    private Cart getOrCreateCurrentCart() {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Customer customer = customerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin khách hàng"));
        return cartRepository.findByCustomerId(customer.getId())
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setCustomer(customer);
                    return cartRepository.save(newCart);
                });
    }

    private CartResponse toCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .sorted(Comparator.comparing(CartItem::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(item -> {
                    Product product = item.getProduct();
                    long subtotal = product.getPrice() * item.getQuantity();
                    return new CartItemResponse(
                            item.getId(),
                            product.getId(),
                            product.getName(),
                            product.getImage(),
                            product.getPrice(),
                            item.getQuantity(),
                            subtotal
                    );
                })
                .toList();

        long totalAmount = itemResponses.stream()
                .mapToLong(CartItemResponse::getSubtotal)
                .sum();

        return new CartResponse(cart.getId(), itemResponses, totalAmount);
    }
}
