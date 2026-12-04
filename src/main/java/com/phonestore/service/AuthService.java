package com.phonestore.service;

import com.phonestore.dto.auth.*;
import com.phonestore.dto.common.MessageResponse;
import com.phonestore.entity.Account;
import com.phonestore.entity.Cart;
import com.phonestore.entity.Customer;
import com.phonestore.entity.Role;
import com.phonestore.entity.enums.AccountStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ConflictException;
import com.phonestore.exception.ForbiddenException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.exception.UnauthorizedException;
import com.phonestore.repository.AccountRepository;
import com.phonestore.repository.CartRepository;
import com.phonestore.repository.CustomerRepository;
import com.phonestore.repository.RoleRepository;
import com.phonestore.security.CustomUserDetails;
import com.phonestore.security.JwtService;
import com.phonestore.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AccountRepository accountRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();

        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email đã tồn tại");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò CUSTOMER"));

        Account account = new Account();
        account.setRole(customerRole);
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(request.getPassword()));
        account.setEmail(email);
        account.setStatus(AccountStatus.HOAT_DONG);
        Account savedAccount = accountRepository.save(account);

        Customer customer = new Customer();
        customer.setAccount(savedAccount);
        customer.setFullName(request.getFullName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        Customer savedCustomer = customerRepository.save(customer);

        Cart cart = new Cart();
        cart.setCustomer(savedCustomer);
        cartRepository.save(cart);

        return new RegisterResponse(
                savedAccount.getId(),
                savedAccount.getUsername(),
                savedAccount.getEmail(),
                customerRole.getName()
        );
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Account account = accountRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> new UnauthorizedException("Sai tên đăng nhập hoặc mật khẩu"));

        if (!passwordEncoder.matches(request.getPassword(), account.getPassword())) {
            throw new UnauthorizedException("Sai tên đăng nhập hoặc mật khẩu");
        }

        if (account.getStatus() == AccountStatus.BI_KHOA) {
            throw new ForbiddenException("Tài khoản đã bị khóa");
        }

        CustomUserDetails userDetails = new CustomUserDetails(account);
        String token = jwtService.generateToken(userDetails);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                new LoginResponse.UserSummary(
                        account.getId(),
                        account.getUsername(),
                        account.getRole().getName()
                )
        );
    }

    @Transactional(readOnly = true)
    public MeResponse getMe() {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        return new MeResponse(
                account.getId(),
                account.getUsername(),
                account.getEmail(),
                account.getRole().getName(),
                account.getStatus()
        );
    }

    @Transactional
    public MessageResponse changePassword(ChangePasswordRequest request) {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        if (!passwordEncoder.matches(request.getOldPassword(), account.getPassword())) {
            throw new BadRequestException("Mật khẩu cũ không chính xác");
        }

        account.setPassword(passwordEncoder.encode(request.getNewPassword()));
        accountRepository.save(account);
        return new MessageResponse("Đổi mật khẩu thành công");
    }
}
