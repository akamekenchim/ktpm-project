package com.bluemoon.bluemoon_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.resident.AddResidentRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.dto.resident.UpdateResidentRequest;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Resident;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.ResidentRepository;

/**
 * Nghiệp vụ nhân khẩu.
 * Dùng HouseholdRepository (không inject HouseholdService) vì HouseholdService gọi
 * markMovedOutByHousehold khi hộ chuyển đi; inject hai chiều sẽ gây vòng phụ thuộc.
 * Trạng thái ABSENT/MOVED_OUT chỉ do ResidentChangeLog hoặc Household gán.
 */
@Service
public class ResidentService {

    public static final String PERMANENT = "PERMANENT";
    public static final String TEMPORARY = "TEMPORARY";
    public static final String ABSENT = "ABSENT";
    public static final String MOVED_OUT = "MOVED_OUT";

    private final ResidentRepository residentRepo;
    private final HouseholdRepository householdRepo;

    public ResidentService(ResidentRepository r, HouseholdRepository h){
        this.residentRepo = r;
        this.householdRepo = h;
    }

    // =================================================================
    // Thêm nhân khẩu
    // =================================================================
    @Transactional
    public ResidentResponse add(AddResidentRequest req){
        Household household = householdRepo.findById(req.householdId()).orElseThrow(() ->
            new NotFoundException("Không tìm thấy hộ gia đình")
        );
        if(!"ACTIVE".equals(household.getHouseholdStatus())){
            throw new BusinessException("Hộ gia đình đã chuyển đi, không thể thêm nhân khẩu");
        }

        String idNumber = normalizeIdNumber(req.idNumber());
        String newStatus = req.residentStatus() == null ? PERMANENT : req.residentStatus();

        Resident resident = null;
        if(idNumber != null && residentRepo.existsByIdNumber(idNumber)){
            Resident existing = residentRepo.findByIdNumber(idNumber).orElse(null);
            // Chỉ người đã chuyển đi (MOVED_OUT) mới được kích hoạt lại; còn lại là trùng CCCD
            if(existing == null || !MOVED_OUT.equals(existing.getResidentStatus())){
                throw new BusinessException("Số CCCD đã tồn tại");
            }
            resident = existing;
            // Trường tùy chọn không gửi thì giữ giá trị cũ
            if(req.dateOfBirth() != null) resident.setDateOfBirth(req.dateOfBirth());
            if(req.gender() != null) resident.setGender(req.gender());
            if(req.phoneNumber() != null) resident.setPhoneNumber(req.phoneNumber());
        } else {
            resident = new Resident();
            resident.setIdNumber(idNumber);
            resident.setDateOfBirth(req.dateOfBirth());
            resident.setGender(req.gender());
            resident.setPhoneNumber(req.phoneNumber());
        }
        resident.setHousehold(household);
        resident.setFullName(req.fullName());
        resident.setRelationToOwner(req.relationToOwner());
        // Status do service gán, client chỉ chọn PERMANENT/TEMPORARY, thiếu thì mặc định PERMANENT
        resident.setResidentStatus(newStatus);

        Resident saved = residentRepo.save(resident);
        return ResidentResponse.from(saved);
    }

    // =================================================================
    // Tra cứu
    // =================================================================
    @Transactional(readOnly = true)
    public ResidentResponse getById(int residentId){
        return ResidentResponse.from(findEntityById(residentId));
    }

    @Transactional(readOnly = true)
    public ResidentResponse getByIdNumber(String idNumber){
        Resident result = residentRepo.findByIdNumber(idNumber).orElseThrow(() ->
            new NotFoundException("Không tìm thấy nhân khẩu với số CCCD đã cho")
        );
        return ResidentResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<ResidentResponse> getByHousehold(int householdId){
        return residentRepo.findByHousehold_HouseholdId(householdId)
                .stream()
                .map(ResidentResponse::from)
                .toList();
    }

    /**
     * Tìm theo họ tên (chứa chuỗi, không phân biệt hoa thường) và/hoặc lọc theo trạng thái.
     * name rỗng được coi như không lọc. Khi có cả hai điều kiện, repository chỉ có hàm tìm
     * theo tên nên danh sách được lọc tiếp theo trạng thái ở đây.
     */
    @Transactional(readOnly = true)
    public List<ResidentResponse> search(String name, String status){
        String keyword = (name == null || name.isBlank()) ? null : name.trim();
        if(status != null){
            validateStatus(status);
        }

        List<Resident> list;
        if(keyword != null){
            list = residentRepo.findByFullNameContainingIgnoreCase(keyword);
            if(status != null){
                list = list.stream()
                        .filter(r -> status.equals(r.getResidentStatus()))
                        .toList();
            }
        } else if(status != null){
            list = residentRepo.findByResidentStatus(status);
        } else {
            list = residentRepo.findAll();
        }

        return list.stream().map(ResidentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long countByStatus(String status){
        validateStatus(status);
        return residentRepo.countByResidentStatus(status);
    }

    // =================================================================
    // Sửa thông tin cá nhân
    // =================================================================
    @Transactional
    public ResidentResponse update(int residentId, UpdateResidentRequest req){
        Resident resident = findEntityById(residentId);

        if(req.fullName() != null){
            resident.setFullName(req.fullName());
        }
        if(req.dateOfBirth() != null){
            resident.setDateOfBirth(req.dateOfBirth());
        }
        if(req.gender() != null){
            resident.setGender(req.gender());
        }
        if(req.idNumber() != null){
            String newIdNumber = normalizeIdNumber(req.idNumber());
            // Chỉ kiểm tra trùng khi CCCD thực sự đổi; gửi lại CCCD của chính mình vẫn hợp lệ
            if(newIdNumber != null
                    && !newIdNumber.equals(resident.getIdNumber())
                    && residentRepo.existsByIdNumber(newIdNumber)){
                throw new BusinessException("Số CCCD đã tồn tại");
            }
            resident.setIdNumber(newIdNumber);
        }
        if(req.phoneNumber() != null){
            resident.setPhoneNumber(req.phoneNumber());
        }
        if(req.relationToOwner() != null){
            resident.setRelationToOwner(req.relationToOwner());
        }

        return ResidentResponse.from(resident);
    }

    // =================================================================
    // Dùng cho ResidentChangeLog và Household
    // =================================================================

    /** Lấy entity để service khác đổi trạng thái; không trả ra ngoài tầng web. */
    public Resident getEntityById(int residentId){
        return findEntityById(residentId);
    }

    /**
     * Đổi trạng thái nhân khẩu. Cố ý không có @Transactional: hàm được gọi trong
     * transaction của ResidentChangeLogService và dựa vào dirty checking của JPA.
     */
    public void changeStatus(Resident resident, String newStatus){
        resident.setResidentStatus(newStatus);
    }

    /** Hộ chuyển đi: mọi nhân khẩu của hộ thành MOVED_OUT (dùng cho HouseholdService). */
    @Transactional
    public void markMovedOutByHousehold(int householdId){
        List<Resident> residents = residentRepo.findByHousehold_HouseholdId(householdId);
        for(Resident resident : residents){
            if(!MOVED_OUT.equals(resident.getResidentStatus())){
                resident.setResidentStatus(MOVED_OUT);
            }
        }
    }

    // =================================================================
    // utilities
    // =================================================================
    private Resident findEntityById(int residentId){
        return residentRepo.findById(residentId).orElseThrow(() ->
            new NotFoundException("Không tìm thấy nhân khẩu")
        );
    }

    /** Chuỗi trắng được lưu thành NULL, để nhiều người chưa có CCCD không vi phạm UNIQUE. */
    private String normalizeIdNumber(String idNumber){
        return (idNumber == null || idNumber.isBlank()) ? null : idNumber.trim();
    }

    private void validateStatus(String status){
        if(!PERMANENT.equals(status) && !TEMPORARY.equals(status)
                && !ABSENT.equals(status) && !MOVED_OUT.equals(status)){
            throw new BusinessException(
                "Trạng thái chỉ có thể là PERMANENT, TEMPORARY, ABSENT hoặc MOVED_OUT");
        }
    }
}
