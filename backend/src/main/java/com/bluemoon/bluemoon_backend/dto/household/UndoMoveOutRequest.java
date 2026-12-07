package com.bluemoon.bluemoon_backend.dto.household;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** Nhân khẩu và xe cần khôi phục khi hoàn tác chuyển đi; danh sách rỗng = không khôi phục ai/xe nào. */
public record UndoMoveOutRequest(
    @NotNull List<@NotNull Integer> residentIds,
    @NotNull List<@NotNull Integer> vehicleIds
){}
