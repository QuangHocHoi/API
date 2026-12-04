package com.phonestore.entity;

import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.entity.enums.PaymentMethod;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "DonHang")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DonHangID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "KhachHangID", nullable = false)
    private Customer customer;

    @Column(name = "NgayDat", nullable = false)
    private LocalDateTime orderDate;

    @Column(name = "TongTien", nullable = false)
    private Long totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "TrangThai", nullable = false, length = 20)
    private OrderStatus status = OrderStatus.CHO_XAC_NHAN;

    @Column(name = "DiaChiGiaoHang", nullable = false, length = 255)
    private String shippingAddress;

    @Column(name = "TenNguoiNhan", nullable = false, length = 100)
    private String receiverName;

    @Column(name = "SDTNguoiNhan", nullable = false, length = 15)
    private String receiverPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "PhuongThucThanhToan", nullable = false, length = 20)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Column(name = "GhiChu", length = 255)
    private String note;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.orderDate == null) {
            this.orderDate = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = OrderStatus.CHO_XAC_NHAN;
        }
        if (this.paymentMethod == null) {
            this.paymentMethod = PaymentMethod.COD;
        }
    }
}
