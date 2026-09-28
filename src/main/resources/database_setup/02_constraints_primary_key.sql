------------------------------------
-- PRIMARY KEYS + AUTO INCREMENTS --
------------------------------------
-- PK for apartment table
alter table apartment
add constraint pk_apartment_id PRIMARY KEY(apartment_id);
alter table apartment 
MODIFY column apartment_id int AUTO_INCREMENT;
-- PK for household table
alter table household
add constraint pk_household_id PRIMARY KEY (household_id);
alter table household 
MODIFY column household_id int AUTO_INCREMENT;
-- PK for resident table
alter table resident
add constraint pk_resident_id PRIMARY KEY (resident_id);
alter table resident 
MODIFY column resident_id int AUTO_INCREMENT;
-- PK for resident change log table
alter table resident_change_log
add constraint pk_resident_log_id PRIMARY KEY (resident_log_id);
alter table resident_change_log 
MODIFY column resident_log_id int AUTO_INCREMENT;
-- PK for fee table
alter table fee
add constraint pk_fee_id PRIMARY KEY (fee_id);
alter table fee 
MODIFY column fee_id int AUTO_INCREMENT;
-- PK for fee_rate table
alter table fee_rate
add constraint pk_fee_rate_id PRIMARY KEY (fee_rate_id);
alter table fee_rate 
MODIFY column fee_rate_id int AUTO_INCREMENT;
-- PK for charge table
alter table charge
add constraint pk_charge_id PRIMARY KEY (charge_id);
alter table charge 
MODIFY column charge_id int AUTO_INCREMENT;
-- PK for payment table
alter table payment
add constraint pk_payment_id PRIMARY KEY (payment_id);
alter table payment 
MODIFY column payment_id int AUTO_INCREMENT;
-- PK for user_account table
alter table user_account
add constraint pk_user_id PRIMARY KEY (user_id);
alter table user_account 
MODIFY column user_id int AUTO_INCREMENT;
-- PK for payment_request table
alter table payment_request
add constraint pk_payment_request_id PRIMARY KEY (payment_request_id);
alter table payment_request 
MODIFY column payment_request_id int AUTO_INCREMENT;
-- PK for vehicle table
alter table vehicle
add constraint pk_vehicle_id PRIMARY KEY (vehicle_id);
alter table vehicle 
MODIFY column vehicle_id int AUTO_INCREMENT;
-- PK for bank trans table
alter table bank_transaction
add constraint pk_bank_transaction_id PRIMARY KEY (bank_transaction_id);
alter table bank_transaction 
MODIFY column bank_transaction_id int AUTO_INCREMENT;
-- PK for audit log table
alter table audit_log
add constraint pk_audit_log_id PRIMARY KEY (audit_log_id);
alter table audit_log 
MODIFY column audit_log_id int AUTO_INCREMENT;


