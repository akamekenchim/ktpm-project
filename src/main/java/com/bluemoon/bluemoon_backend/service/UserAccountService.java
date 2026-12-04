package com.bluemoon.bluemoon_backend.service;
import java.util.List;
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
            throw new BusinessException("Tên đăng nhập đã tồn tại");
        }
        if(req.email() != null && userRepo.existsByEmail(req.email())){
            throw new BusinessException("Email đã được sử dụng");
        }
        if("RESIDENT".equals(req.role()) && req.residentId() == null){
            throw new BusinessException("Tài khoản cư dân cần gắn với một nhân khẩu");
        }
        Resident resident = null;
        if (req.residentId() != null) {
            Resident temp = (residentRepo.findById(req.residentId())).orElseThrow(() ->
                new NotFoundException("Không tìm thấy nhân khẩu")
            );
            resident = temp;
            if(userRepo.existsByResident_ResidentId(req.residentId())){
                throw new BusinessException("Nhân khẩu này đã có tài khoản");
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
            new NotFoundException("Không tìm thấy tài khoản")
        );
        return UserAccountResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<UserAccountResponse> getAll() {
        return userRepo.findAllByOrderByUserIdAsc().stream().map(UserAccountResponse::from).toList();
    }

    /** Tài khoản của người đang đăng nhập (username lấy từ token). */
    @Transactional(readOnly = true)
    public UserAccountResponse getByUsername(String username) {
        return UserAccountResponse.from(getEntityByUsername(username));
    }

    /** Cho service khác gán created_by/collected_by. Không @Transactional: chạy trong transaction của caller. */
    public UserAccount getEntityByUsername(String username) {
        return userRepo.findByUsername(username).orElseThrow(() ->
            new NotFoundException("Không tìm thấy tài khoản")
        );
    }

    /** Khóa/mở tài khoản. Gọi lại khi đã ở đúng trạng thái thì không đổi gì. Không khóa được ADMIN đang hoạt động cuối cùng. */
    @Transactional
    public UserAccountResponse setEnabled(int userId, boolean enabled) {
        UserAccount u = userRepo.findById(userId).orElseThrow(
            () -> new NotFoundException("Không tìm thấy tài khoản")
        );
        if (!enabled && "ADMIN".equals(u.getRole()) && Boolean.TRUE.equals(u.getEnabled())
                && userRepo.findByRoleAndEnabledTrueOrderByUserIdAsc("ADMIN").stream()
                        .allMatch(a -> a.getUserId().equals(u.getUserId()))) {
            throw new BusinessException("Không thể khóa tài khoản quản trị đang hoạt động cuối cùng");
        }
        u.setEnabled(enabled);
        return UserAccountResponse.from(u);
    }

    /** Tạo ADMIN đầu tiên; trả false (không làm gì) nếu DB đã có ADMIN. */
    @Transactional
    public boolean createBootstrapAdminIfNone(String username, String password) {
        if (!userRepo.findByRole("ADMIN").isEmpty()) {
            return false;
        }
        register(new RegisterRequest(username, password, null, null, null, "ADMIN", null));
        return true;
    }

    /** Chỉ đổi mật khẩu của chính mình: username lấy từ token. */
    @Transactional 
    public void changePassword(String username, ChangePasswordRequest req){
        UserAccount u = getEntityByUsername(username);
        boolean isMatch = encoder.matches(req.oldPassword(), u.getPasswordHash());
        if(!isMatch){
            throw new BusinessException("Mật khẩu hiện tại không đúng");
        }
        if((req.newPassword()).equals(req.oldPassword())){
            throw new BusinessException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        String encodedNewPassword = encoder.encode(req.newPassword());
        u.setPasswordHash(encodedNewPassword);
    }

    /** Chỉ sửa thông tin của chính mình: username lấy từ token. */
    @Transactional
    public UserAccountResponse updateAccount(String username, UpdateAccountRequest req) {
        UserAccount u = getEntityByUsername(username);

        if (req.fullName() != null) {
            u.setFullName(req.fullName());
        }

        if (req.phoneNumber() != null) {
            u.setPhoneNumber(req.phoneNumber());
        }

        if (req.email() != null) {
            String email = req.email().isBlank() ? null : req.email();   // chuỗi trắng = xóa email
            if(email != null && !email.equals(u.getEmail())){
                if(userRepo.existsByEmail(email)){
                    throw new BusinessException("Email đã được sử dụng");
                }
            }
            u.setEmail(email);
        }

        return UserAccountResponse.from(u);
    }
}