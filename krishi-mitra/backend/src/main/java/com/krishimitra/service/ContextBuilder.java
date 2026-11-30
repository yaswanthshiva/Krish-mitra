package com.krishimitra.service;

import com.krishimitra.agent.AgentContext;
import com.krishimitra.common.NotFoundException;
import com.krishimitra.entity.Farm;
import com.krishimitra.entity.Farmer;
import com.krishimitra.repository.FarmRepository;
import com.krishimitra.repository.FarmerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/** Builds the farmer's location and crop context that agents need (district, coordinates, registered crops). */
@Service
public class ContextBuilder {
    private final FarmerRepository farmers;
    private final FarmRepository farms;

    public ContextBuilder(FarmerRepository farmers, FarmRepository farms) { this.farmers = farmers; this.farms = farms; }

    @Transactional(readOnly = true)
    public AgentContext.Profile profile(Long farmerId) {
        Farmer f = farmers.findById(farmerId).orElseThrow(() -> new NotFoundException("Farmer not found"));
        String district = f.getDistrict();
        Double lat = null, lon = null;
        Set<String> crops = new LinkedHashSet<>();
        for (Farm farm : farms.findByFarmerIdOrderByCreatedAtAsc(farmerId)) {
            if (lat == null && farm.getLatitude() != null && farm.getLongitude() != null) {
                lat = farm.getLatitude(); lon = farm.getLongitude();
                if (farm.getDistrict() != null && !farm.getDistrict().isBlank()) district = farm.getDistrict();
            }
            if ((district == null || district.isBlank()) && farm.getDistrict() != null) district = farm.getDistrict();
            farm.getCrops().forEach(c -> crops.add(c.getName()));
        }
        return new AgentContext.Profile(farmerId, district, f.getState(), lat, lon, new ArrayList<>(crops));
    }
}
