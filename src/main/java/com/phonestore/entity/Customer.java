package com.phonestore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "KhachHang")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "KhachHangID")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "TaiKhoanID", nullable = false, unique = true)
    private Account account;

    @Column(name = "HoTen", nullable = false, length = 100)
    private String fullName;

    @Column(name = "SDT", length = 15)
    private String phone;

    @Column(name = "DiaChi", length = 255)
    private String address;
}
