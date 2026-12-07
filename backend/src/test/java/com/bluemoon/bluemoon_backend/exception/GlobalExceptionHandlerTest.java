package com.bluemoon.bluemoon_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.UncategorizedSQLException;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void duplicateUsername_returns409WithFriendlyMessage() {
        var cause = new SQLIntegrityConstraintViolationException(
                "Duplicate entry 'abc' for key 'user_account.uq_username'", "23000", 1062);

        ResponseEntity<ErrorResponse> res =
                handler.handleDataIntegrity(new DataIntegrityViolationException("x", cause));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().message()).isEqualTo("Tên đăng nhập đã tồn tại");
    }

    @Test
    void foreignKeyOnDelete_returns409() {
        var cause = new SQLIntegrityConstraintViolationException(
                "Cannot delete or update a parent row", "23000", 1451);

        ResponseEntity<ErrorResponse> res =
                handler.handleDataIntegrity(new DataIntegrityViolationException("x", cause));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().message()).contains("dữ liệu liên quan");
    }

    @Test
    void trigger45000_returnsTriggerMessageAs409() {
        var cause = new SQLException("Tổng tiền nộp vượt quá công nợ phải thu", "45000", 1644);

        ResponseEntity<ErrorResponse> res =
                handler.handleDataAccess(new UncategorizedSQLException("insert", "sql", cause));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().message()).isEqualTo("Tổng tiền nộp vượt quá công nợ phải thu");
    }

    @Test
    void otherDatabaseError_returns500WithGenericMessage() {
        ResponseEntity<ErrorResponse> res =
                handler.handleDataAccess(new DataAccessResourceFailureException("mất kết nối"));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().message()).doesNotContain("mất kết nối");
    }

    @Test
    void unknownException_returns500WithoutLeakingDetails() {
        ResponseEntity<ErrorResponse> res = handler.handleOther(new RuntimeException("bí mật nội bộ"));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().message()).doesNotContain("bí mật");
    }
}