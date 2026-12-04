package com.bluemoon.bluemoon_backend.dto.stats;

import java.time.LocalDate;
import java.util.List;

/**
 * Bảng đóng góp của một kỳ (mẫu sổ Hình 1-1): mỗi hộ một dòng, mỗi khoản một cột.
 * - fees: các cột, sắp theo feeName.
 * - rows: các hộ có charge trong kỳ, sắp theo householdCode.
 * - Row.paid: cùng thứ tự với fees; ô = số đã nộp, 0 nếu có charge mà chưa nộp,
 *   null nếu hộ không có charge của khoản đó.
 * - columnTotals: cùng thứ tự với fees (ô null tính là 0).
 */
public record ContributionTableResponse(
    LocalDate period,
    List<FeeColumn> fees,
    List<Row> rows,
    List<Long> columnTotals,
    long grandTotal
){
    public record FeeColumn(int feeId, String feeName){}

    public record Row(int householdId, String householdCode, List<Long> paid, long total){}
}
