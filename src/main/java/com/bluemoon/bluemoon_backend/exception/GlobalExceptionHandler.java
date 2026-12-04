package com.bluemoon.bluemoon_backend.exception;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;
import com.bluemoon.bluemoon_backend.service.AuthService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Mã lỗi MySQL
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;
    private static final int MYSQL_COLUMN_NOT_NULL = 1048;
    private static final int MYSQL_FK_PARENT_ROW   = 1451; // xóa/sửa bản ghi cha còn con
    private static final int MYSQL_FK_CHILD_ROW    = 1452; // thêm/sửa bản ghi con trỏ vào cha không tồn tại
    private static final int MYSQL_CHECK_VIOLATED  = 3819;

    // SQLSTATE do trigger ném bằng SIGNAL SQLSTATE '45000'
    private static final String SQLSTATE_TRIGGER = "45000";

    // Tên UNIQUE constraint (trong 04_constraints.sql) -> thông báo cho người dùng
    private static final Map<String, String> UNIQUE_MESSAGES = new LinkedHashMap<>();
    static {
        UNIQUE_MESSAGES.put("uq_apartment_code", "Mã căn hộ đã tồn tại");
        UNIQUE_MESSAGES.put("uq_household_code", "Mã hộ gia đình đã tồn tại");
        UNIQUE_MESSAGES.put("uq_id_number", "Số CCCD đã tồn tại");
        UNIQUE_MESSAGES.put("uq_username", "Tên đăng nhập đã tồn tại");
        UNIQUE_MESSAGES.put("uq_email", "Email đã được sử dụng");
        UNIQUE_MESSAGES.put("uq_resident_id", "Cư dân này đã có tài khoản");
        UNIQUE_MESSAGES.put("uq_fee_rate_fee_applies_from",
                "Đã có mức giá cho khoản thu, đối tượng và ngày hiệu lực này");
        UNIQUE_MESSAGES.put("uq_charge_household_fee_period",
                "Hộ này đã có công nợ cho khoản thu và kỳ này");
        UNIQUE_MESSAGES.put("uq_payment_receipt_no", "Số biên lai đã tồn tại");
        UNIQUE_MESSAGES.put("uq_vehicle_plate_number", "Biển số xe đã được đăng ký");
    }

    // Hàm phụ dựng response, để các handler bên dưới không lặp code
    private ResponseEntity<ErrorResponse> build(HttpStatusCode status, String message,
                                                Map<String, String> fieldErrors) {
        ErrorResponse body = new ErrorResponse(status.value(), message, fieldErrors, LocalDateTime.now());
        return ResponseEntity.status(status).body(body);
    }

    // Đi dọc chuỗi nguyên nhân (getCause) để tìm SQLException gốc của JDBC
    private SQLException findSqlException(Throwable t) {
        while (t != null) {
            if (t instanceof SQLException sql) {
                return sql;
            }
            Throwable cause = t.getCause();
            t = (cause == t) ? null : cause;
        }
        return null;
    }

    // ---------------- Lỗi nghiệp vụ ----------------

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        return build(HttpStatus.CONFLICT, e.getMessage(), null);
    }

    // ---------------- Lỗi request (400) ----------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError er : e.getBindingResult().getFieldErrors()) {
            // Một field có thể vi phạm nhiều ràng buộc -> nối message lại, không ghi đè
            errors.merge(er.getField(), er.getDefaultMessage(), (a, b) -> a + "; " + b);
        }
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // JSON hỏng, sai kiểu dữ liệu, thiếu body...
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "Nội dung yêu cầu không đúng định dạng JSON", null);
    }

    // Ví dụ GET /api/users/abc trong khi id là int
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(HttpStatus.BAD_REQUEST,
                "Tham số '" + e.getName() + "' có giá trị không hợp lệ", null);
    }

    // ---------------- Lỗi từ cơ sở dữ liệu ----------------

    // UNIQUE / FK / NOT NULL / CHECK vi phạm
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException e) {
        SQLException sql = findSqlException(e);
        String raw = (sql != null && sql.getMessage() != null) ? sql.getMessage() : "";
        int code = (sql != null) ? sql.getErrorCode() : 0;

        String message;
        switch (code) {
            case MYSQL_DUPLICATE_ENTRY -> {
                message = "Dữ liệu bị trùng với bản ghi đã có";
                for (Map.Entry<String, String> entry : UNIQUE_MESSAGES.entrySet()) {
                    if (raw.contains(entry.getKey())) {
                        message = entry.getValue();
                        break;
                    }
                }
            }
            case MYSQL_FK_PARENT_ROW ->
                    message = "Không thể xóa hoặc sửa vì còn dữ liệu liên quan đang sử dụng";
            case MYSQL_FK_CHILD_ROW ->
                    message = "Dữ liệu tham chiếu không tồn tại";
            case MYSQL_COLUMN_NOT_NULL ->
                    message = "Thiếu dữ liệu bắt buộc";
            case MYSQL_CHECK_VIOLATED ->
                    message = "Giá trị không thỏa ràng buộc của hệ thống";
            default -> {
                log.warn("Vi phạm ràng buộc DB chưa được ánh xạ: {}", raw, e);
                message = "Dữ liệu vi phạm ràng buộc toàn vẹn của cơ sở dữ liệu";
            }
        }
        return build(HttpStatus.CONFLICT, message, null);
    }

    // Các lỗi DB còn lại. Trigger SIGNAL '45000' (vd: nộp vượt công nợ) cũng rơi vào đây
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException e) {
        SQLException sql = findSqlException(e);
        if (sql != null && SQLSTATE_TRIGGER.equals(sql.getSQLState())) {
            // MESSAGE_TEXT của trigger đã là câu tiếng Việt cho người dùng
            return build(HttpStatus.CONFLICT, sql.getMessage(), null);
        }
        log.error("Lỗi truy cập cơ sở dữ liệu", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại sau", null);
    }

    // ---------------- Đăng nhập / phân quyền ----------------
    // Lỗi ném trong controller/service. Lỗi ở tầng filter (thiếu token...) do SecurityConfig trả về.

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException e) {
        return build(HttpStatus.FORBIDDEN, SecurityConfig.MSG_FORBIDDEN, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException e) {
        String message = (e instanceof BadCredentialsException)
                ? AuthService.LOGIN_FAILED : SecurityConfig.MSG_UNAUTHORIZED;
        return build(HttpStatus.UNAUTHORIZED, message, null);
    }

    // Không xác thực được vì lỗi hệ thống (mất DB...), không phải vì sai mật khẩu
    @ExceptionHandler(AuthenticationServiceException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationService(AuthenticationServiceException e) {
        log.error("Lỗi hệ thống khi xác thực", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại sau", null);
    }

    // ---------------- Dự phòng ----------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception e) {
        // Lỗi do chính Spring MVC ném (404 sai đường dẫn, 405 sai method, thiếu tham số...)
        // đã mang sẵn mã HTTP -> giữ nguyên mã đó, đừng biến thành 500
        if (e instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            String message = switch (status.value()) {
                case 404 -> "Không tìm thấy đường dẫn";
                case 405 -> "Phương thức không được hỗ trợ";
                case 415 -> "Kiểu nội dung không được hỗ trợ";
                default -> "Yêu cầu không hợp lệ";
            };
            return build(status, message, null);
        }
        log.error("Lỗi không xác định", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại sau", null);
    }
}