use project_ktpm;
set FOREIGN_KEY_CHECKS = 0;
drop table if exists apartment;
drop table if exists household;
drop table if exists resident;
drop table if exists resident_change_log;
drop table if exists fee;
drop table if exists fee_rate;
drop table if exists payment;
drop table if exists charge;
drop table if exists user_account;
drop table if exists vehicle;
drop table if exists bank_transaction;
drop table if EXISTS payment_request;
drop table if exists audit_log;
SET FOREIGN_KEY_CHECKS = 1;


create table apartment(
    apartment_id INT,
    apartment_code varchar(15),
    apartment_floor INT,
    apartment_area decimal(8, 2),
    apartment_type varchar(15),
    apartment_status VARCHAR(20),
    note varchar(50)
);

create table household(
    household_id INT,
    apartment_id INT,
    household_code VARCHAR(15),
    move_in_date DATE,
    move_out_date DATE,
    household_status varchar(20)
);

create table resident(
    resident_id INT,
    household_id int,
    full_name varchar(50),
    date_of_birth date,
    gender varchar(10),
    id_number varchar(17),
    phone_number varchar(17),
    relation_to_owner varchar(30),
    resident_status varchar(20)
);


create table resident_change_log(
    resident_log_id INT,
    resident_id INT,
    change_type varchar(20),
    from_date DATE,
    to_date DATE,
    note varchar(30)
);

create table fee(
    fee_id INT,
    fee_name varchar(50),
    fee_category varchar(30),
    calc_method varchar(30),
    description varchar(128),
    start_date date,
    end_date DATE,
    status varchar(30),
    created_by int
);

create table fee_rate(
    fee_rate_id INT,
    fee_id INT,
    applies_to VARCHAR(30),
    amount BIGINT,
    effective_from date,
    effective_to date
);

create table charge(
    charge_id INT,
    household_id INT,
    fee_id INT,
    period date,
    amount_due BIGINT,
    due_date date,
    created_at datetime,
    created_by int
);

create table payment(
    payment_id INT,
    charge_id INT,
    amount BIGINT,
    paid_at DATETIME,
    method VARCHAR(20),
    receipt_no varchar(20),
    collected_by int,
    bank_transaction_id int,
    note varchar(50)
);

create table user_account(
    user_id INT,
    username varchar(30),
    password_hash VARCHAR(128),
    full_name varchar(50),
    email varchar(50),
    phone_number varchar(17),
    role varchar(20),
    resident_id int,
    enabled TINYINT,
    created_at DATETIME,
    updated_at DATETIME
);

create table vehicle(
    vehicle_id INT,
    household_id INT,
    plate_number varchar(20),
    vehicle_type varchar(20),
    brand varchar(30),
    registered_date date,
    vehicle_status varchar(20)
);

create table payment_request(
    payment_request_id INT,
    charge_id INT,
    payment_code varchar(30),
    amount BIGINT,
    qr_content varchar(255),
    request_status varchar(20),
    created_at datetime,
    expires_at datetime
);

create table bank_transaction(
    bank_transaction_id INT,
    provider_tx_id varchar(50),
    reference_code varchar(50),
    gateway varchar(30),
    amount BIGINT,
    content varchar(255),
    transaction_date datetime,
    transfer_type varchar(10),
    raw_payload text,
    match_status varchar(20),
    received_at datetime
);

create table audit_log(
    audit_log_id INT,
    user_id INT,
    action varchar(30),
    entity_type varchar(30),
    entity_id INT,
    old_value text,
    new_value text,
    created_at datetime
);