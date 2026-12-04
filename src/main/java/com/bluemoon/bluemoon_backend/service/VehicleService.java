package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.vehicle.AddVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.UpdateVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.VehicleResponse;
import com.bluemoon.bluemoon_backend.entity.Household;
import com.bluemoon.bluemoon_backend.entity.Vehicle;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.HouseholdRepository;
import com.bluemoon.bluemoon_backend.repository.VehicleRepository;

@Service
public class VehicleService {
    private final VehicleRepository vehicleRepo;
    private final HouseholdRepository householdRepo;

    // Cố ý dùng HouseholdRepository thay vì HouseholdService để tránh vòng phụ thuộc
    public VehicleService(VehicleRepository v, HouseholdRepository h){
        this.vehicleRepo = v;
        this.householdRepo = h;
    }

    @Transactional
    public VehicleResponse add(AddVehicleRequest req){
        Household h = householdRepo.findById(req.householdId()).orElseThrow(() ->
            new NotFoundException("Cannot find the household with the given ID!"));
        if(!"ACTIVE".equals(h.getHouseholdStatus())){
            throw new BusinessException("This household is not active, cannot register vehicles!");
        }

        LocalDate registered = req.registeredDate() != null ? req.registeredDate() : LocalDate.now();
        Vehicle v = vehicleRepo.findByPlateNumber(req.plateNumber()).orElse(null);
        if(v != null){
            if("ACTIVE".equals(v.getVehicleStatus())){
                throw new BusinessException("This plate number is already registered!");
            }
            // Xe đã CANCELLED: kích hoạt lại bản ghi cũ cho hộ mới
        } else {
            v = new Vehicle();
            v.setPlateNumber(req.plateNumber());
        }
        v.setHousehold(h);
        v.setVehicleType(req.vehicleType());
        v.setBrand(req.brand());
        v.setRegisteredDate(registered);
        v.setVehicleStatus("ACTIVE");
        return VehicleResponse.from(vehicleRepo.save(v));
    }

    @Transactional(readOnly = true)
    public VehicleResponse getById(int vehicleId){
        return VehicleResponse.from(findEntityById(vehicleId));
    }

    @Transactional(readOnly = true)
    public VehicleResponse getByPlate(String plateNumber){
        Vehicle v = vehicleRepo.findByPlateNumber(plateNumber).orElseThrow(() ->
            new NotFoundException("Cannot find the vehicle with the given plate number!"));
        return VehicleResponse.from(v);
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getByHousehold(int householdId, String status){
        if(status != null && !"ACTIVE".equals(status) && !"CANCELLED".equals(status)){
            throw new BusinessException("Status can only be \"ACTIVE\" or \"CANCELLED\"!");
        }
        if(!householdRepo.existsById(householdId)){
            throw new NotFoundException("Cannot find the household with the given ID!");
        }
        List<Vehicle> list = new ArrayList<>();
        if(status == null){
            list.addAll(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(householdId, "ACTIVE"));
            list.addAll(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(householdId, "CANCELLED"));
        } else {
            list.addAll(vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(householdId, status));
        }
        return list.stream().map(VehicleResponse::from).toList();
    }

    @Transactional
    public VehicleResponse update(int vehicleId, UpdateVehicleRequest req){
        Vehicle v = findEntityById(vehicleId);
        if(req.brand() != null){
            v.setBrand(req.brand());
        }
        return VehicleResponse.from(v);
    }

    @Transactional
    public VehicleResponse cancel(int vehicleId){
        Vehicle v = findEntityById(vehicleId);
        if(!"ACTIVE".equals(v.getVehicleStatus())){
            throw new BusinessException("This vehicle has already been cancelled!");
        }
        v.setVehicleStatus("CANCELLED");
        return VehicleResponse.from(v);
    }

    /** Cho Charge: số xe đang gửi của hộ theo loại. */
    @Transactional(readOnly = true)
    public long countActive(int householdId, String type){
        return vehicleRepo.countByHousehold_HouseholdIdAndVehicleTypeAndVehicleStatus(householdId, type, "ACTIVE");
    }

    /** Cho Household: hủy mọi xe ACTIVE khi hộ chuyển đi. */
    @Transactional
    public void cancelByHousehold(int householdId){
        for(Vehicle v : vehicleRepo.findByHousehold_HouseholdIdAndVehicleStatus(householdId, "ACTIVE")){
            v.setVehicleStatus("CANCELLED");
        }
    }

    private Vehicle findEntityById(int vehicleId){
        return vehicleRepo.findById(vehicleId).orElseThrow(() ->
            new NotFoundException("Cannot find the vehicle with the given ID!"));
    }
}
