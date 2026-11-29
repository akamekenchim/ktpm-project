package com.bluemoon.bluemoon_backend.entity;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity 
@Table (name = "resident_change_log")
public class ResidentChangeLog {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "resident_log_id", nullable = false)
    private Integer residentLogId;

    @ManyToOne(fetch = FetchType.LAZY) 
    @JoinColumn (name = "resident_id", nullable = false)
    private Resident resident;

    @Column (name = "change_type", length = 20, nullable = false)
    private String changeType;

    @Column (name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column (name = "to_date")
    private LocalDate toDate;

    @Column (name = "note", length = 30)
    private String note;

    public Integer getResidentLogId() {
        return residentLogId;
    }

    public void setResidentLogId(Integer residentLogId) {
        this.residentLogId = residentLogId;
    }

    public Resident getResident() {
        return resident;
    }

    public void setResident(Resident resident) {
        this.resident = resident;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public void setFromDate(LocalDate fromDate) {
        this.fromDate = fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public void setToDate(LocalDate toDate) {
        this.toDate = toDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
/*
create table resident_change_log(
    resident_log_id INT,
    resident_id INT,
    change_type varchar(20),
    from_date DATE,
    to_date DATE,
    note varchar(30)
); 

alter table resident_change_log
modify column resident_id int not null;
alter table resident_change_log
modify column change_type varchar(20) not null;
alter table resident_change_log
modify column from_date date not null;
alter table resident_change_log
add constraint chk_resident_log_to_date
check(to_date is null or to_date >= from_date);

*/