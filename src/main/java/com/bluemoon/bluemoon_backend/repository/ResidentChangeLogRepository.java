package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
public interface ResidentChangeLogRepository extends JpaRepository<ResidentChangeLog, Integer>{
    List<ResidentChangeLog> findByResident_ResidentIdOrderByFromDateDesc(int residentId);
    List<ResidentChangeLog> findByResident_ResidentIdAndChangeType(int residentId, String changeType);
    long countByChangeType(String changeType);
    List<ResidentChangeLog> findByFromDateBetween(LocalDate startDate, LocalDate endDate);
}
