package com.bluemoon.bluemoon_backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.bluemoon.bluemoon_backend.service.UserAccountService;

/**
 * Tạo ADMIN đầu tiên cho DB mới. Chỉ chạy khi có đủ app.bootstrap-admin.username/password
 * VÀ DB chưa có tài khoản ADMIN nào; thiếu property thì không làm gì.
 */
@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UserAccountService userAccountService;
    private final String username;
    private final String password;

    public BootstrapAdminRunner(UserAccountService userAccountService,
                                @Value("${app.bootstrap-admin.username:}") String username,
                                @Value("${app.bootstrap-admin.password:}") String password) {
        this.userAccountService = userAccountService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (userAccountService.createBootstrapAdminIfNone(username.trim(), password)) {
            log.warn("Đã tạo tài khoản ADMIN đầu tiên '{}'. Hãy đổi mật khẩu và xóa app.bootstrap-admin.* khỏi cấu hình.",
                    username.trim());
        }
    }
}
