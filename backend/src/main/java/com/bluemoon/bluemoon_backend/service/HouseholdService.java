package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.household.AddHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.dto.household.MoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UndoMoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UpdateHouseholdRequest;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;

@Service 
public class HouseholdService{
    private final HouseholdRepository householdRepo;
    private final ApartmentService apartmentService;
    private final ResidentService residentService;
    private final VehicleService vehicleService;

    public HouseholdService(HouseholdRepository h, ApartmentService a, ResidentService r, VehicleService v){
        this.householdRepo = h;
        this.apartmentService = a;
        this.residentService = r;
        this.vehicleService = v;
    }

    @Transactional 
    public HouseholdResponse add(AddHouseholdRequest req){
        Apartment apartment = apartmentService.getEntityById(req.apartmentId());
        if(householdRepo.existsByHouseholdCode(req.householdCode())){
            throw new BusinessException("Mã hộ gia đình đã tồn tại");
        }
        if(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(req.apartmentId(), "ACTIVE")){
            throw new BusinessException("Căn hộ này đang có hộ gia đình ở");
        }
        List<Household> listActive = householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(req.apartmentId());
        if(!listActive.isEmpty() && (req.moveInDate()).isBefore((listActive.get(0)).getMoveOutDate())){
            throw new BusinessException("Hộ gia đình vẫn còn nhân khẩu, không thể thực hiện thao tác này");
        }

        Household h = new Household();
        h.setApartment(apartment);
        h.setHouseholdCode(req.householdCode());
        h.setMoveInDate(req.moveInDate());
        h.setHouseholdStatus("ACTIVE");
        Household res = householdRepo.save(h);
        apartmentService.markOccupied(apartment);
        return HouseholdResponse.from(res);
    }   

    @Transactional (readOnly = true)
    public HouseholdResponse getById(int householdId){
        Optional<Household> found = householdRepo.findById(householdId);
        Household result = found.orElseThrow(() ->
            new NotFoundException("Không tìm thấy hộ gia đình")
        );
        return HouseholdResponse.from(result);
    }
    @Transactional (readOnly = true)
    public HouseholdResponse getByCode(String householdCode){
        Optional<Household> found = householdRepo.findByHouseholdCode(householdCode);
        Household result = found.orElseThrow(() ->
            new NotFoundException("Không tìm thấy hộ gia đình với mã đã cho")
        );
        return HouseholdResponse.from(result);
    }
    @Transactional (readOnly = true)
    public List<HouseholdResponse> getAll(String householdStatus){
        List<Household> list;
        if(householdStatus == null){
            list = householdRepo.findAll();
        }
        else{
            if(!householdStatus.equals("ACTIVE") && !householdStatus.equals("MOVED_OUT")){
                throw new BusinessException("Trạng thái hộ gia đình chỉ có thể là ACTIVE hoặc MOVED_OUT");
            }
            list = householdRepo.findByHouseholdStatus(householdStatus);
        }
        return list.stream().map(HouseholdResponse::from).toList();
    }

    @Transactional
    public HouseholdResponse moveOut(int householdId, MoveOutRequest req){
        Household h = findEntityById(householdId);

        if(!"ACTIVE".equals(h.getHouseholdStatus())){
            throw new BusinessException("Hộ gia đình đã chuyển đi trước đó");
        }
        if(req.moveOutDate().isBefore(h.getMoveInDate())){
            throw new BusinessException("Ngày chuyển đi không được trước ngày chuyển đến");
        }

        h.setMoveOutDate(req.moveOutDate());
        h.setHouseholdStatus("MOVED_OUT");
        apartmentService.markVacant(h.getApartment());
        // Hộ chuyển đi: toàn bộ nhân khẩu của hộ thành MOVED_OUT, mọi xe bị hủy gửi
        residentService.markMovedOutByHousehold(householdId);
        vehicleService.cancelByHousehold(householdId);

        return HouseholdResponse.from(h);
    }

    /**
     * Hoàn tác chuyển đi. DB không lưu trạng thái trước khi chuyển đi nên người dùng chọn
     * nhân khẩu và xe cần khôi phục. Không đụng công nợ, phiếu thu, lịch sử biến đổi.
     */
    @Transactional
    public HouseholdResponse undoMoveOut(int householdId, UndoMoveOutRequest req){
        Household h = findEntityById(householdId);

        if(!"MOVED_OUT".equals(h.getHouseholdStatus())){
            throw new BusinessException("Hộ gia đình chưa chuyển đi, không có gì để hoàn tác");
        }
        int apartmentId = h.getApartment().getApartmentId();
        if(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(apartmentId, "ACTIVE")){
            throw new BusinessException("Căn hộ này đang có hộ gia đình ở");
        }
        if(householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(apartmentId).stream()
                .anyMatch(other -> movedInAfter(other, h))){
            throw new BusinessException("Căn hộ đã có hộ khác chuyển vào sau khi hộ này chuyển đi, không thể hoàn tác");
        }

        residentService.restoreByHousehold(householdId, req.residentIds());
        vehicleService.restoreByHousehold(householdId, req.vehicleIds());
        h.setHouseholdStatus("ACTIVE");
        h.setMoveOutDate(null);
        apartmentService.markOccupied(h.getApartment());

        return HouseholdResponse.from(h);
    }

    @Transactional
    public HouseholdResponse update(int householdId, UpdateHouseholdRequest req){
        Household h = findEntityById(householdId);

        if(req.householdCode() != null && !req.householdCode().equals(h.getHouseholdCode())){
            if(householdRepo.existsByHouseholdCode(req.householdCode())){
                throw new BusinessException("Mã hộ gia đình đã tồn tại");
            }
            h.setHouseholdCode(req.householdCode());
        }

        if(req.moveInDate() != null){
            validateMoveInDate(h, req.moveInDate());
            h.setMoveInDate(req.moveInDate());
        }

        return HouseholdResponse.from(h);
    }

    @Transactional(readOnly = true)
    public List<HouseholdResponse> getHistoryByApartment(int apartmentId){
        apartmentService.getEntityById(apartmentId);

        return householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(apartmentId)
                .stream()
                .map(HouseholdResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public HouseholdResponse getCurrentByApartment(int apartmentId){
        apartmentService.getEntityById(apartmentId);

        Household h = householdRepo.findByApartment_ApartmentIdAndHouseholdStatus(apartmentId, "ACTIVE")
                .orElseThrow(() -> new NotFoundException("Căn hộ này hiện không có hộ gia đình đang ở"));

        return HouseholdResponse.from(h);
    }

    @Transactional(readOnly = true)
    public long countByStatus(String status){
        validateStatus(status);
        return householdRepo.countByHouseholdStatus(status);
    }

    /* utilities */
    private Household findEntityById(int householdId){
        return householdRepo.findById(householdId).orElseThrow(() ->
            new NotFoundException("Không tìm thấy hộ gia đình")
        );
    }

    /** Các hộ cùng căn không ở chồng thời gian; cùng ngày chuyển vào thì hộ tạo sau là hộ vào sau. */
    private boolean movedInAfter(Household other, Household h){
        int byDate = other.getMoveInDate().compareTo(h.getMoveInDate());
        return byDate > 0 || (byDate == 0 && other.getHouseholdId() > h.getHouseholdId());
    }

    private void validateMoveInDate(Household h, LocalDate moveInDate){
        if(h.getMoveOutDate() != null && moveInDate.isAfter(h.getMoveOutDate())){
            throw new BusinessException("Ngày chuyển đến không được sau ngày chuyển đi");
        }

        List<Household> history = householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(
                h.getApartment().getApartmentId());
        int index = history.indexOf(h);

        if(index + 1 < history.size()){
            Household previous = history.get(index + 1);
            if(moveInDate.isBefore(previous.getMoveOutDate())){
                throw new BusinessException("Ngày chuyển đến trùng với thời gian ở của hộ trước");
            }
        }
    }

    private void validateStatus(String status){
        if(!"ACTIVE".equals(status) && !"MOVED_OUT".equals(status)){
            throw new BusinessException("Trạng thái hộ gia đình chỉ có thể là ACTIVE hoặc MOVED_OUT");
        }
    }
}