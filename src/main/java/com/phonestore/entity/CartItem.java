package com.phonestore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "ChiTietGioHang",
        uniqueConstraints = @UniqueConstraint(columnNames = {"GioHangID", "SanPhamID"})
)
@Getter
@Setter
@NoArgsConstructor
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ChiTietGioHangID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "GioHangID", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SanPhamID", nullable = false)
    private Product product;

    @Column(name = "SoLuong", nullable = false)
    private Integer quantity;
}
