package com.bluemoon.bluemoon_backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bluemoon.bluemoon_backend.dto.apartment.AddApartmentRequest;
import com.bluemoon.bluemoon_backend.dto.apartment.ApartmentResponse;
import com.bluemoon.bluemoon_backend.dto.apartment.UpdateApartmentRequest;
import com.bluemoon.bluemoon_backend.entity.Apartment;
import com.bluemoon.bluemoon_backend.exception.BusinessException;
import com.bluemoon.bluemoon_backend.exception.NotFoundException;
import com.bluemoon.bluemoon_backend.repository.ApartmentRepository;

@Service 
public class ApartmentService {
    private final ApartmentRepository apartmentRepo;
    public ApartmentService(ApartmentRepository a){
        this.apartmentRepo = a;
    }

    @Transactional 
    public ApartmentResponse add(AddApartmentRequest req){
        if(apartmentRepo.existsByApartmentCode(req.apartmentCode())){
            throw new BusinessException(">_< This apartment code has already been taken!");
        }
        validateTypeByFloor(req.apartmentType(), req.apartmentFloor());
        Apartment ap = new Apartment();
        ap.setApartmentArea(req.apartmentArea());
        ap.setApartmentCode(req.apartmentCode());
        ap.setNote(req.note());
        ap.setApartmentFloor(req.apartmentFloor());
        if(req.apartmentStatus() != null){
            ap.setApartmentStatus(req.apartmentStatus());
        }
        else{
            ap.setApartmentStatus("VACANT");
        }
        ap.setApartmentType(req.apartmentType());

        Apartment saved = apartmentRepo.save(ap);
        return ApartmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ApartmentResponse getById(int apartmentId){
        Optional<Apartment> a = apartmentRepo.findById(apartmentId);
        Apartment result = a.orElseThrow(() ->
            new NotFoundException("C-cannot find the apartment having the given ID..!")
        );
        return ApartmentResponse.from(result);
    }

    @Transactional(readOnly = true)
    public ApartmentResponse getByCode(String apartmentCode){
        Optional<Apartment> a = apartmentRepo.findByApartmentCode(apartmentCode);
        Apartment result = a.orElseThrow(() ->
            new NotFoundException("C-cannot find the apartment having the given code..!")
        );
        return ApartmentResponse.from(result);
    }
    @Transactional(readOnly = true)
    public List<ApartmentResponse> getAll(String status){
        List<Apartment> list;
        if(status == null){
            list = apartmentRepo.findAll();
        } else {
            if(!status.equals("VACANT") && !status.equals("OCCUPIED")){
                throw new BusinessException("Status can only be \"VACANT\" or \"OCCUPIED\"!");
            }
            list = apartmentRepo.findByApartmentStatus(status);
        }
        return list.stream().map(ApartmentResponse::from).toList();
    }
    @Transactional 
    public ApartmentResponse updateApartment(int apartmentId, UpdateApartmentRequest req){
        Optional<Apartment> temp = apartmentRepo.findById(apartmentId);
        Apartment a = temp.orElseThrow(() ->
            new NotFoundException("C-cannot find the apartment having the given ID..!")
        );
        if(req.apartmentArea() != null){
            a.setApartmentArea(req.apartmentArea());
        }
        if(req.apartmentType() != null){
            if(req.apartmentType() != null){
                validateTypeByFloor(req.apartmentType(), a.getApartmentFloor()); // thêm dòng này
                a.setApartmentType(req.apartmentType());
            }
            a.setApartmentType(req.apartmentType());
        }
        if(req.note() != null){
            a.setNote(req.note());
        }

        return ApartmentResponse.from(a);
    }
    @Transactional (readOnly = true)
    public long countByStatus(String status){
        if(!status.equals("VACANT") && !status.equals("OCCUPIED")){
            throw new BusinessException("Status can only be \"VACANT\" or \"OCCUPIED\"!");
        }
        long count = apartmentRepo.countByApartmentStatus(status);
        return count;
    }

    /* utilities */
    /* mô tả tòa nhà trong tài liệu: tầng 1 kiot, 4 tầng đế (2–5), 24 tầng ở (6–29), tầng 30 penthouse */
    private void validateTypeByFloor(String type, int floor){
        String expected;
        if(floor == 1) expected = "KIOT";
        else if(floor <= 5) expected = "PODIUM";
        else if(floor <= 29) expected = "RESIDENTIAL";
        else expected = "PENTHOUSE";

        if(!expected.equals(type)){
            throw new BusinessException("Floor " + floor + " must be of type " + expected + "!");
        }
    }

    Apartment getEntityById(int id) {
        return apartmentRepo.findById(id).orElseThrow(() ->
            new NotFoundException("C-cannot find the apartment having the given ID..!")
        );
    }

    void markOccupied(Apartment a) {
        a.setApartmentStatus("OCCUPIED");
    }

    void markVacant(Apartment a) {
        a.setApartmentStatus("VACANT");
    }
}
