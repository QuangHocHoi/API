package com.phonestore.security;

import com.phonestore.entity.Account;
import com.phonestore.entity.enums.AccountStatus;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class CustomUserDetails implements UserDetails {

    private final Long accountId;
    private final String username;
    private final String password;
    private final String email;
    private final String roleName;
    private final AccountStatus status;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(Account account) {
        this.accountId = account.getId();
        this.username = account.getUsername();
        this.password = account.getPassword();
        this.email = account.getEmail();
        this.roleName = account.getRole().getName();
        this.status = account.getStatus();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + this.roleName));
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != AccountStatus.BI_KHOA;
    }

    @Override
    public boolean isEnabled() {
        return status == AccountStatus.HOAT_DONG;
    }
}
