package com.bluemoon.bluemoon_backend.dto.useraccount;
import jakarta.validation.constraints.*;

public record ChangePasswordRequest(
    @NotBlank @Size (min = 7, max = 72)
    String oldPassword,

    @NotBlank @Size (min = 7, max = 72) @MaxUtf8Bytes (72)
    String newPassword

) {} 