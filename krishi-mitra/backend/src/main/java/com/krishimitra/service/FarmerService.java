package com.krishimitra.service;

import com.krishimitra.common.LanguageUtil;
import com.krishimitra.common.NotFoundException;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.entity.Crop;
import com.krishimitra.entity.Farm;
import com.krishimitra.entity.Farmer;
import com.krishimitra.repository.FarmRepository;
import com.krishimitra.repository.FarmerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FarmerService {
    private final FarmerRepository farmers;
    private final FarmRepository farms;

    public FarmerService(FarmerRepository farmers, FarmRepository farms) { this.farmers = farmers; this.farms = farms; }

    public static FarmerDto toDto(Farmer f) {
        return new FarmerDto(f.getId(), f.getName(), f.getMobile(), f.getVillage(), f.getDistrict(), f.getState(),
                f.getPreferredLanguage(), f.isConsentToStoreRecordings());
    }
    static FarmDto toDto(Farm f) {
        return new FarmDto(f.getId(), f.getName(), f.getLandAreaAcres(), f.getIrrigationMethod(), f.getVillage(), f.getDistrict(),
                f.getLatitude(), f.getLongitude(), f.getCrops().stream().map(FarmerService::toDto).toList());
    }
    static CropDto toDto(Crop c) { return new CropDto(c.getId(), c.getName(), c.getVariety(), c.getGrowthStage(), c.getSowingDate()); }

    public FarmerDto profile(Long id) { return toDto(find(id)); }

    public FarmerDto update(Long id, ProfileUpdate u) {
        Farmer f = find(id);
        if (u.name() != null && !u.name().isBlank()) f.setName(u.name().trim());
        if (u.village() != null) f.setVillage(u.village());
        if (u.district() != null) f.setDistrict(u.district());
        if (u.state() != null) f.setState(u.state());
        if (u.preferredLanguage() != null) f.setPreferredLanguage(LanguageUtil.normalize(u.preferredLanguage()));
        if (u.consentToStoreRecordings() != null) f.setConsentToStoreRecordings(u.consentToStoreRecordings());
        return toDto(farmers.save(f));
    }

    @Transactional(readOnly = true)
    public List<FarmDto> farms(Long farmerId) { return farms.findByFarmerIdOrderByCreatedAtAsc(farmerId).stream().map(FarmerService::toDto).toList(); }

    @Transactional
    public FarmDto addFarm(Long farmerId, FarmRequest r) {
        Farm f = new Farm();
        f.setFarmer(farmers.getReferenceById(farmerId));
        f.setName(r.name()); f.setLandAreaAcres(r.landAreaAcres()); f.setIrrigationMethod(r.irrigationMethod());
        f.setVillage(r.village()); f.setDistrict(r.district()); f.setLatitude(r.latitude()); f.setLongitude(r.longitude());
        return toDto(farms.save(f));
    }

    @Transactional
    public FarmDto addCrop(Long farmerId, Long farmId, CropRequest r) {
        Farm farm = farms.findByIdAndFarmerId(farmId, farmerId).orElseThrow(() -> new NotFoundException("Farm not found"));
        Crop c = new Crop();
        c.setFarm(farm); c.setName(r.name().trim()); c.setVariety(r.variety()); c.setGrowthStage(r.growthStage()); c.setSowingDate(r.sowingDate());
        farm.getCrops().add(c);
        return toDto(farms.save(farm));
    }

    private Farmer find(Long id) { return farmers.findById(id).orElseThrow(() -> new NotFoundException("Farmer not found")); }
}
