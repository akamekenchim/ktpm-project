package com.bluemoon.bluemoon_backend.service;
import java.util.Optional;

import com.bluemoon.bluemoon_backend.dto.useraccount.ChangePasswordRequest;
// DTO (bước 1)
import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UpdateAccountRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;

// Entity
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.UserAccount;

// Exception (bước 2b)
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;

// Repository
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;
import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

// Spring
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class UserAccountService {

    private final UserAccountRepository userRepo;
    private final ResidentRepository residentRepo;
    private final PasswordEncoder encoder;

    // Constructor injection: Spring tự truyền vào (không cần @Autowired khi chỉ có 1 constructor)
    public UserAccountService(UserAccountRepository userRepo,
                              ResidentRepository residentRepo,
                              PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.residentRepo = residentRepo;
        this.encoder = encoder;
    }

    @Transactional
    public UserAccountResponse register(RegisterRequest req) {
        if(userRepo.existsByUsername(req.username())){
            throw new BusinessException("This username has already been taken >_<");
        }
        if(req.email() != null && userRepo.existsByEmail(req.email())){
            throw new BusinessException("This e-mail has already been registered TwT");
        }
        if("RESIDENT".equals(req.role()) && req.residentId() == null){
            throw new BusinessException("E-Error! No resident ID found >_<");
        }
        Resident resident = null;
        if (req.residentId() != null) {
            Resident temp = (residentRepo.findById(req.residentId())).orElseThrow(() ->
                new NotFoundException("C-Cannot find the resident with the specified ID TwT")
            );
            resident = temp;
            if(userRepo.existsByResident_ResidentId(req.residentId())){
                throw new BusinessException("B-But you already have an account -_-");
            }
        }

        UserAccount u = new UserAccount();
        u.setUsername(req.username());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setFullName(req.fullName());
        u.setEmail(req.email());
        u.setPhoneNumber(req.phoneNumber());
        u.setRole(req.role());
        u.setResident(resident);

        UserAccount saved = userRepo.save(u);
        return UserAccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public UserAccountResponse getById(int userId) {
        Optional<UserAccount> u = userRepo.findById(userId);
        UserAccount result = u.orElseThrow(() ->
            new NotFoundException("C-Cannot find the account with the specified ID TwT")
        );
        return UserAccountResponse.from(result);
    }

    @Transactional 
    public void changePassword(int userId, ChangePasswordRequest req){
        UserAccount u = userRepo.findById(userId).orElseThrow(
            () -> new NotFoundException("C-Cannot find the account with the specified ID TwT")
        );
        boolean isMatch = encoder.matches(req.oldPassword(), u.getPasswordHash());
        if(!isMatch){
            throw new BusinessException("The passwords don't match!");
        }
        if((req.newPassword()).equals(req.oldPassword())){
            throw new BusinessException("The old password matches the new one! Please choose a different password");
        }

        String encodedNewPassword = encoder.encode(req.newPassword());
        u.setPasswordHash(encodedNewPassword);
    }

    @Transactional
    public UserAccountResponse updateAccount(int userId, UpdateAccountRequest req) {
        UserAccount u = userRepo.findById(userId).orElseThrow(
            () -> new NotFoundException("C-Cannot find the account with the specified ID TwT")
        );

        if (req.fullName() != null) {
            u.setFullName(req.fullName());
        }

        if (req.phoneNumber() != null) {
            u.setPhoneNumber(req.phoneNumber());
        }

        if (req.email() != null) {
            if(!(req.email().equals(u.getEmail()))){
                if(userRepo.existsByEmail(req.email())){
                    throw new BusinessException("This email has already been used by another user");
                }
            }
            u.setEmail(req.email());
        }

        return UserAccountResponse.from(u);
    }
}