package com.phonestore.repository;

import com.phonestore.entity.CartItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);

    @EntityGraph(attributePaths = {"product", "cart"})
    Optional<CartItem> findByIdAndCartId(Long id, Long cartId);
}
