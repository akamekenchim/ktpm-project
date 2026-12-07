package com.bluemoon.bluemoon_backend.repository;

import com.bluemoon.bluemoon_backend.entity.ResidentChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

//biến đổi nhân khẩu, tạm vắng, tạm trú... cho cơ quan chức năng

public interface ResidentChangeLogRepository extends JpaRepository<ResidentChangeLog, Integer>{
    List<ResidentChangeLog> findByResident_ResidentIdOrderByFromDateDesc(int residentId);
    List<ResidentChangeLog> findByResident_ResidentIdAndChangeType(int residentId, String changeType);
    boolean existsByResident_ResidentIdAndChangeTypeAndToDateIsNull(int residentId, String changeType);
}
