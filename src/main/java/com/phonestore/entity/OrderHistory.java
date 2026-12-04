package com.phonestore.entity;

import com.phonestore.entity.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "LichSuDonHang")
@Getter
@Setter
@NoArgsConstructor
public class OrderHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LichSuID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DonHangID", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "TrangThaiCu", length = 20)
    private OrderStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "TrangThaiMoi", nullable = false, length = 20)
    private OrderStatus newStatus;

    @Column(name = "ThoiGian", nullable = false)
    private LocalDateTime time;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "NguoiThucHienID", nullable = false)
    private Account performedBy;

    @Column(name = "GhiChu", length = 255)
    private String note;

    @PrePersist
    protected void onCreate() {
        if (this.time == null) {
            this.time = LocalDateTime.now();
        }
    }
}
