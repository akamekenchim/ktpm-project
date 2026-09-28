------------------
-- FOREIGN KEYS --
------------------

alter table household
add constraint fk_household_apartment FOREIGN KEY (apartment_id) REFERENCES apartment(apartment_id);

alter table resident
add constraint fk_resident_household FOREIGN KEY (household_id) REFERENCES household(household_id);

alter table resident_change_log
add constraint fk_resident_change_log_resident FOREIGN KEY (resident_id) REFERENCES resident(resident_id);

alter table user_account
add constraint fk_user_account_resident FOREIGN KEY (resident_id) REFERENCES resident(resident_id);

alter table vehicle
add constraint fk_vehicle_household FOREIGN KEY (household_id) REFERENCES household(household_id);

alter table fee
add constraint fk_fee_user_account FOREIGN KEY (created_by) REFERENCES user_account(user_id);

alter table fee_rate
add constraint fk_fee_rate_fee FOREIGN KEY (fee_id) REFERENCES fee(fee_id);

alter table charge
add constraint fk_charge_household FOREIGN KEY (household_id) REFERENCES household(household_id);

alter table charge
add constraint fk_charge_fee FOREIGN KEY (fee_id) REFERENCES fee(fee_id);

alter table charge
add constraint fk_charge_user_account FOREIGN KEY (created_by) REFERENCES user_account(user_id);

alter table payment
add constraint fk_payment_charge FOREIGN KEY (charge_id) REFERENCES charge(charge_id);

alter table payment
add constraint fk_payment_user_account FOREIGN KEY (collected_by) REFERENCES user_account(user_id);

alter table payment
add constraint fk_payment_bank_transaction FOREIGN KEY (bank_transaction_id) REFERENCES bank_transaction(bank_transaction_id);

alter table payment_request
add constraint fk_payment_request_charge FOREIGN KEY (charge_id) REFERENCES charge(charge_id);

alter table audit_log
add constraint fk_audit_log_user_account FOREIGN KEY (user_id) REFERENCES user_account(user_id);