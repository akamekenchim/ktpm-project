package com.bluemoon.bluemoon_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "resident")
public class Resident {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "resident_id")
    private Integer residentId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "household_id", nullable = false)
    private Household household;

    @Column (name = "full_name", length = 50, nullable = false)
    private String fullName;

    @Column (name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column (name = "gender", length = 10)
    private String gender; 

    @Column (name = "id_number", length = 17)
    private String idNumber;

    @Column (name = "phone_number", length = 17)
    private String phoneNumber; 

    @Column (name = "relation_to_owner", length = 30, nullable = false)
    private String relationToOwner; 

    @Column (name = "resident_status", length = 20, nullable = false)
    private String residentStatus;

    public Integer getResidentId() {
        return residentId;
    }

    public void setResidentId(Integer residentId) {
        this.residentId = residentId;
    }

    public Household getHousehold() {
        return household;
    }

    public void setHousehold(Household household) {
        this.household = household;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getIdNumber() {
        return idNumber;
    }

    public void setIdNumber(String idNumber) {
        this.idNumber = idNumber;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getRelationToOwner() {
        return relationToOwner;
    }

    public void setRelationToOwner(String relationToOwner) {
        this.relationToOwner = relationToOwner;
    }

    public String getResidentStatus() {
        return residentStatus;
    }

    public void setResidentStatus(String residentStatus) {
        this.residentStatus = residentStatus;
    }

}
/*
create table resident(
    gender varchar(10),
    id_number varchar(17),
    phone_number varchar(17),
    relation_to_owner varchar(30),
    resident_status varchar(20)
);
alter table resident
add constraint uq_id_number UNIQUE(id_number);
alter table resident
modify column household_id int not null;
alter table resident
modify column full_name varchar(50) not null;
alter table resident
MODIFY column relation_to_owner varchar(30) not null;
alter table resident
modify column resident_status varchar(20) not null; */