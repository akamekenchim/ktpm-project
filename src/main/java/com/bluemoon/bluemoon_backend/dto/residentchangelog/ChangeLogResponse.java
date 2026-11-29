package com.bluemoon.bluemoon_backend.dto.residentchangelog;

import java.time.LocalDate;

import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;

public record ChangeLogResponse(
    Integer residentLogId,
    Integer residentId,
    String residentName,
    String changeType,
    LocalDate fromDate,
    LocalDate toDate,
    String note
){
    public static ChangeLogResponse from(ResidentChangeLog log){
        Resident r = log.getResident();
        return new ChangeLogResponse(
            log.getResidentLogId(),
            r.getResidentId(),
            r.getFullName(),
            log.getChangeType(),
            log.getFromDate(),
            log.getToDate(),
            log.getNote());
    }
}
