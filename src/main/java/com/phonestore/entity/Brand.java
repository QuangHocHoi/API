package com.phonestore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ThuongHieu")
@Getter
@Setter
@NoArgsConstructor
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ThuongHieuID")
    private Long id;

    @Column(name = "TenThuongHieu", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "Logo", length = 255)
    private String logo;
}
