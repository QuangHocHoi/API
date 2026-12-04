package com.phonestore.entity;

import com.phonestore.entity.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "SanPham")
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "SanPhamID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DanhMucID", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ThuongHieuID", nullable = false)
    private Brand brand;

    @Column(name = "TenSanPham", nullable = false, length = 150)
    private String name;

    @Column(name = "GiaBan", nullable = false)
    private Long price;

    @Column(name = "SoLuongTon", nullable = false)
    private Integer stock;

    @Column(name = "MoTa", columnDefinition = "TEXT")
    private String description;

    @Column(name = "HinhAnh", length = 255)
    private String image;

    @Column(name = "ThongSo", length = 500)
    private String specs;

    @Enumerated(EnumType.STRING)
    @Column(name = "TrangThai", nullable = false, length = 20)
    private ProductStatus status = ProductStatus.DANG_BAN;

    @Column(name = "NgayTao", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.status == null) {
            this.status = ProductStatus.DANG_BAN;
        }
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
