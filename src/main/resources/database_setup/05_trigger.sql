drop Trigger if EXISTS trg_payment_check_overpay;
DELIMITER $$
CREATE TRIGGER trg_payment_check_overpay
BEFORE INSERT ON payment
FOR EACH ROW
BEGIN
    DECLARE v_amount_due BIGINT;
    DECLARE v_total_paid BIGINT;

    SELECT amount_due INTO v_amount_due
    FROM charge WHERE charge_id = NEW.charge_id;

    SELECT COALESCE(SUM(amount), 0) INTO v_total_paid
    FROM payment WHERE charge_id = NEW.charge_id;

    IF (v_total_paid + NEW.amount) > v_amount_due THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Tổng tiền nộp vượt quá công nợ phải thu';
    END IF;
END $$

DELIMITER ;