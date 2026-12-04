package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.household.AddHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.dto.household.MoveOutRequest;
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
            throw new BusinessException("T-This household code has already been taken >_<");
        }
        if(householdRepo.existsByApartment_ApartmentIdAndHouseholdStatus(req.apartmentId(), "ACTIVE")){
            throw new BusinessException("T-The household already is in use >_<");
        }
        List<Household> listActive = householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(req.apartmentId());
        if(!listActive.isEmpty() && (req.moveInDate()).isBefore((listActive.get(0)).getMoveOutDate())){
            throw new BusinessException("T-This household still has people inside of it :(");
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
            new NotFoundException("C-Cannot find the household with the given ID >_<")
        );
        return HouseholdResponse.from(result);
    }
    @Transactional (readOnly = true)
    public HouseholdResponse getByCode(String householdCode){
        Optional<Household> found = householdRepo.findByHouseholdCode(householdCode);
        Household result = found.orElseThrow(() ->
            new NotFoundException("C-Cannot find the household with the given code >_<")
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
                throw new BusinessException("B-but the status can only be \"ACTIVE\" or \"MOVED_OUT\"...!");
            }
            list = householdRepo.findByHouseholdStatus(householdStatus);
        }
        return list.stream().map(HouseholdResponse::from).toList();
    }

    @Transactional
    public HouseholdResponse moveOut(int householdId, MoveOutRequest req){
        Household h = findEntityById(householdId);

        if(!"ACTIVE".equals(h.getHouseholdStatus())){
            throw new BusinessException("This household has already moved out!");
        }
        if(req.moveOutDate().isBefore(h.getMoveInDate())){
            throw new BusinessException("Move-out date cannot be before move-in date!");
        }

        h.setMoveOutDate(req.moveOutDate());
        h.setHouseholdStatus("MOVED_OUT");
        apartmentService.markVacant(h.getApartment());
        // Hộ chuyển đi: toàn bộ nhân khẩu của hộ thành MOVED_OUT, mọi xe bị hủy gửi
        residentService.markMovedOutByHousehold(householdId);
        vehicleService.cancelByHousehold(householdId);

        return HouseholdResponse.from(h);
    }

    @Transactional
    public HouseholdResponse update(int householdId, UpdateHouseholdRequest req){
        Household h = findEntityById(householdId);

        if(req.householdCode() != null && !req.householdCode().equals(h.getHouseholdCode())){
            if(householdRepo.existsByHouseholdCode(req.householdCode())){
                throw new BusinessException("This household code has already been taken!");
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
                .orElseThrow(() -> new NotFoundException("This apartment has no active household!"));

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
            new NotFoundException("C-Cannot find the household with the given ID >_<")
        );
    }

    private void validateMoveInDate(Household h, LocalDate moveInDate){
        if(h.getMoveOutDate() != null && moveInDate.isAfter(h.getMoveOutDate())){
            throw new BusinessException("Move-in date cannot be after move-out date!");
        }

        List<Household> history = householdRepo.findByApartment_ApartmentIdOrderByMoveInDateDesc(
                h.getApartment().getApartmentId());
        int index = history.indexOf(h);

        if(index + 1 < history.size()){
            Household previous = history.get(index + 1);
            if(moveInDate.isBefore(previous.getMoveOutDate())){
                throw new BusinessException("Move-in date overlaps with the previous household!");
            }
        }
    }

    private void validateStatus(String status){
        if(!"ACTIVE".equals(status) && !"MOVED_OUT".equals(status)){
            throw new BusinessException("Status can only be \"ACTIVE\" or \"MOVED_OUT\"!");
        }
    }
}