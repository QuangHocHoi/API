package com.phonestore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "DanhMuc")
@Getter
@Setter
@NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DanhMucID")
    private Long id;

    @Column(name = "TenDanhMuc", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "MoTa", length = 255)
    private String description;
}
