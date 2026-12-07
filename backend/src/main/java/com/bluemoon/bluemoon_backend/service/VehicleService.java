package com.bluemoon.bluemoon_backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
            new NotFoundException("Không tìm thấy hộ gia đình"));
        if(!"ACTIVE".equals(h.getHouseholdStatus())){
            throw new BusinessException("Hộ gia đình đã chuyển đi, không thể đăng ký xe");
        }

        LocalDate registered = req.registeredDate() != null ? req.registeredDate() : LocalDate.now();
        Vehicle v = vehicleRepo.findByPlateNumber(req.plateNumber()).orElse(null);
        if(v != null){
            if("ACTIVE".equals(v.getVehicleStatus())){
                throw new BusinessException("Biển số xe đã được đăng ký");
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
            new NotFoundException("Không tìm thấy xe với biển số đã cho"));
        return VehicleResponse.from(v);
    }

    /** Tra cứu xe toàn chung cư; tham số null hoặc trắng = không lọc theo tham số đó. */
    @Transactional(readOnly = true)
    public List<VehicleResponse> search(String status, String type, String plate){
        String s = normalizeFilter(status);
        String t = normalizeFilter(type);
        validateStatus(s);
        if(t != null && !"MOTORBIKE".equals(t) && !"CAR".equals(t)){
            throw new BusinessException("Loại xe chỉ có thể là MOTORBIKE hoặc CAR");
        }
        return vehicleRepo.search(s, t, normalizeFilter(plate)).stream().map(VehicleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> getByHousehold(int householdId, String status){
        validateStatus(status);
        if(!householdRepo.existsById(householdId)){
            throw new NotFoundException("Không tìm thấy hộ gia đình");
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
            throw new BusinessException("Xe đã được hủy đăng ký trước đó");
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

    /** Cho Household: hoàn tác chuyển đi, đăng ký lại các xe được chọn. */
    @Transactional
    public void restoreByHousehold(int householdId, Collection<Integer> vehicleIds){
        Set<Integer> ids = new HashSet<>(vehicleIds);
        List<Vehicle> selected = vehicleRepo
                .findByHousehold_HouseholdIdAndVehicleStatus(householdId, "CANCELLED").stream()
                .filter(v -> ids.contains(v.getVehicleId()))
                .toList();
        if(selected.size() != ids.size()){
            throw new BusinessException("Có xe không thuộc hộ này hoặc không ở trạng thái đã hủy");
        }
        for(Vehicle v : selected){
            v.setVehicleStatus("ACTIVE");
        }
    }

    private void validateStatus(String status){
        if(status != null && !"ACTIVE".equals(status) && !"CANCELLED".equals(status)){
            throw new BusinessException("Trạng thái xe chỉ có thể là ACTIVE hoặc CANCELLED");
        }
    }

    private String normalizeFilter(String value){
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Vehicle findEntityById(int vehicleId){
        return vehicleRepo.findById(vehicleId).orElseThrow(() ->
            new NotFoundException("Không tìm thấy xe"));
    }
}
