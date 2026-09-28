



/*
#	Đề nói gì	Dạng
1	Xem các khoản phí của một hộ, kỳ mới nhất trước	đi xuyên quan hệ + OrderBy...Desc
2	Danh sách phải thu của mọi hộ trong một kỳ (để gửi thông báo thu tiền)	findBy
3	Kiểm tra charge (hộ, khoản, kỳ) đã sinh chưa, tránh sinh trùng khi chạy lại	existsBy 3 điều kiện
4	Lấy đúng charge của (hộ, khoản, kỳ)	Optional 3 điều kiện
5	Các charge của một khoản thu (thống kê theo khoản)	đi xuyên quan hệ
6	Tổng số tiền phải thu trong một kỳ (thống kê)	@Query với SUM
7	Các charge chưa đóng đủ trong một kỳ	@Query với subquery
8	Các charge quá hạn chưa đóng đủ tại một ngày	@Query với subquery
*/