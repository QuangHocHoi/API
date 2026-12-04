package com.phonestore.repository;

import com.phonestore.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @EntityGraph(attributePaths = {"account", "account.role"})
    Optional<Customer> findByAccountId(Long accountId);

    @EntityGraph(attributePaths = {"account", "account.role"})
    Optional<Customer> findWithAccountById(Long id);

    @EntityGraph(attributePaths = {"account"})
    @Query("""
            SELECT c FROM Customer c
            WHERE (:keyword IS NULL
                OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR c.phone LIKE CONCAT('%', :keyword, '%')
                OR LOWER(c.account.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Customer> searchCustomers(@Param("keyword") String keyword, Pageable pageable);
}
