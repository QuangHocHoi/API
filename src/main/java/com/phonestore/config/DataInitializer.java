package com.phonestore.config;

import com.phonestore.entity.Account;
import com.phonestore.entity.Role;
import com.phonestore.entity.enums.AccountStatus;
import com.phonestore.repository.AccountRepository;
import com.phonestore.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public void run(String... args) {
        roleRepository.findByName("CUSTOMER")
                .orElseGet(() -> roleRepository.save(new Role(null, "CUSTOMER")));

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseGet(() -> roleRepository.save(new Role(null, "ADMIN")));

        if (accountRepository.findByUsername("admin").isEmpty()) {
            Account admin = new Account();
            admin.setRole(adminRole);
            admin.setUsername("admin");
            admin.setPassword("123456");
            admin.setEmail("admin@phonestore.vn");
            admin.setStatus(AccountStatus.HOAT_DONG);
            accountRepository.save(admin);
        }
    }
}
