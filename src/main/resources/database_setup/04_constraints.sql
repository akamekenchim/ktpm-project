use project_ktpm;
alter table apartment
add constraint uq_apartment_code UNIQUE (apartment_code);
alter table apartment
modify column apartment_code VARCHAR(15) NOT null;
alter table apartment
modify column apartment_floor int NOT null;
alter table apartment
modify column apartment_area decimal(8, 2) NOT null;
alter table apartment
modify column apartment_type varchar(15) NOT null default 'RESIDENTIAL';
alter table apartment
modify column apartment_status varchar(20) NOT null default 'VACANT';
alter table apartment
add constraint chk_apartment_apartment_floor
CHECK (apartment_floor <= 30 and apartment_floor >= 1);
alter table apartment
add constraint chk_apartment_apartment_area
CHECK (apartment_area > 0);
alter table apartment
add constraint chk_apartment_apartment_type
CHECK (apartment_type in ('KIOT', 'PODIUM', 'RESIDENTIAL', 'PENTHOUSE'));
alter table apartment
add constraint chk_apartment_apartment_status
CHECK (apartment_status IN ('VACANT', 'OCCUPIED'));

-- HOUSEHOLD --

alter table household 
add constraint uq_household_code unique (household_code);
alter table household
modify column apartment_id int not null;
alter table household
MODIFY column household_code varchar(15) not null;
alter table household
MODIFY column household_status varchar(20) not null default 'ACTIVE';
alter table household
add constraint chk_household_status
check(household_status in ('ACTIVE', 'MOVED_OUT'));
alter table household
add constraint chk_household_move_out_date
check (move_out_date is null or move_out_date >= move_in_date);

-- RESIDENT --

alter table resident
add constraint uq_id_number UNIQUE(id_number);
alter table resident
modify column household_id int not null;
alter table resident
modify column full_name varchar(50) not null;
alter table resident
MODIFY column relation_to_owner varchar(30) not null;
alter table resident
modify column resident_status varchar(20) not null;
alter table resident
add constraint chk_resident_gender
check(gender in ('MALE', 'FEMALE', 'OTHER'));
alter table resident
add constraint chk_resident_resident_status
check(resident_status in ('PERMANENT', 'TEMPORARY', 'ABSENT', 'MOVED_OUT'));

-- RESIDENT_CHANGE_LOG --

alter table resident_change_log
modify column resident_id int not null;
alter table resident_change_log
modify column change_type varchar(20) not null;
alter table resident_change_log
modify column from_date date not null;
alter table resident_change_log
add constraint chk_resident_log_to_date
check(to_date is null or to_date >= from_date);
alter table resident_change_log
add constraint chk_resident_log_change_type
check(change_type in ('TAM_TRU', 'TAM_VANG', 'CHUYEN_DEN', 'CHUYEN_DI'));

-- USER ACCOUNT --
alter table user_account
add constraint uq_username unique (username);
alter table user_account
add constraint uq_email unique(email);
alter table user_account
add constraint uq_resident_id unique(resident_id);
alter table user_account
modify column username varchar(30) not null;
alter table user_account
modify column password_hash varchar(128) not null;
alter table user_account
modify column role varchar(20) not null;
alter table user_account
modify column enabled TINYINT not null default 1;
alter table user_account
modify column created_at DATETIME NOT NULL default CURRENT_TIMESTAMP;
alter table user_account
modify column updated_at DATETIME NOT NULL default CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
alter table user_account
add constraint chk_user_account_role
check(role in ('ADMIN', 'RESIDENT'));

-- FEE --

alter table fee
modify column fee_name varchar(50) not null;
alter table fee
modify column fee_category varchar(30) not null;
alter table fee
modify column calc_method varchar(30) not null;
alter table fee
modify column start_date date not null;
alter table fee
modify column status varchar(30) not null default 'ACTIVE';
alter table fee
modify column created_by int not null;
alter table fee
add constraint chk_fee_category
check(fee_category in ('MANDATORY', 'VOLUNTARY', 'COLLECTION_ON_BEHALF'));
alter table fee
add constraint chk_fee_calc_method
check(calc_method in ('PER_M2', 'PER_VEHICLE', 'FIXED', 'MANUAL'));
alter table fee
add constraint chk_fee_status
check(status in ('ACTIVE', 'CLOSED'));
alter table fee
add constraint chk_fee_end_date
check(end_date is null or end_date >= start_date);

-- FEE_RATE --

alter table fee_rate
add constraint uq_fee_rate_fee_applies_from unique (fee_id, applies_to, effective_from);
alter table fee_rate
modify column fee_id int not null;
alter table fee_rate
modify column applies_to varchar(30) not null default 'ALL';
alter table fee_rate
modify column amount bigint not null;
alter table fee_rate
modify column effective_from date not null;
alter table fee_rate
add constraint chk_fee_rate_amount
check(amount >= 0);
alter table fee_rate
add constraint chk_fee_rate_effective_to
check(effective_to is null or effective_to >= effective_from);

-- CHARGE --

alter table charge
add constraint uq_charge_household_fee_period unique (household_id, fee_id, period);
alter table charge
modify column household_id int not null;
alter table charge
modify column fee_id int not null;
alter table charge
modify column period date not null;
alter table charge
modify column amount_due bigint not null;
alter table charge
modify column created_at datetime not null default CURRENT_TIMESTAMP;
alter table charge
add constraint chk_charge_amount_due
check(amount_due >= 0);

-- PAYMENT --

alter table payment
add constraint uq_payment_receipt_no unique (receipt_no);
alter table payment
add constraint uq_payment_bank_transaction_id unique (bank_transaction_id);
alter table payment
modify column charge_id int not null;
alter table payment
modify column amount bigint not null;
alter table payment
modify column paid_at datetime not null default CURRENT_TIMESTAMP;
alter table payment
modify column method varchar(20) not null;
alter table payment
add constraint chk_payment_amount
check(amount > 0);
alter table payment
add constraint chk_payment_method
check(method in ('CASH', 'BANK_TRANSFER'));

-- VEHICLE --

alter table vehicle
add constraint uq_vehicle_plate_number unique (plate_number);
alter table vehicle
modify column household_id int not null;
alter table vehicle
modify column plate_number varchar(20) not null;
alter table vehicle
modify column vehicle_type varchar(20) not null;
alter table vehicle
modify column vehicle_status varchar(20) not null default 'ACTIVE';
alter table vehicle
add constraint chk_vehicle_type
check(vehicle_type in ('MOTORBIKE', 'CAR'));
alter table vehicle
add constraint chk_vehicle_status
check(vehicle_status in ('ACTIVE', 'CANCELLED'));

-- PAYMENT_REQUEST --

alter table payment_request
add constraint uq_payment_request_payment_code unique (payment_code);
alter table payment_request
modify column charge_id int not null;
alter table payment_request
modify column payment_code varchar(30) not null;
alter table payment_request
modify column amount bigint not null;
alter table payment_request
modify column request_status varchar(20) not null default 'PENDING';
alter table payment_request
modify column created_at datetime not null default CURRENT_TIMESTAMP;
alter table payment_request
add constraint chk_payment_request_amount
check(amount > 0);
alter table payment_request
add constraint chk_payment_request_status
check(request_status in ('PENDING', 'PAID', 'EXPIRED'));

-- BANK_TRANSACTION --

alter table bank_transaction
add constraint uq_bank_transaction_provider_tx_id unique (provider_tx_id);
alter table bank_transaction
modify column provider_tx_id varchar(50) not null;
alter table bank_transaction
modify column amount bigint not null;
alter table bank_transaction
modify column transaction_date datetime not null;
alter table bank_transaction
modify column match_status varchar(20) not null default 'UNPROCESSED';
alter table bank_transaction
modify column received_at datetime not null default CURRENT_TIMESTAMP;
alter table bank_transaction
add constraint chk_bank_transaction_match_status
check(match_status in ('UNPROCESSED', 'MATCHED', 'UNMATCHED'));

-- AUDIT_LOG --

alter table audit_log
modify column action varchar(30) not null;
alter table audit_log
modify column entity_type varchar(30) not null;
alter table audit_log
modify column created_at datetime not null default CURRENT_TIMESTAMP;