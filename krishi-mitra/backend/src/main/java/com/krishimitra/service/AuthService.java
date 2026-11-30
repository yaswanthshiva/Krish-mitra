package com.krishimitra.service;

import com.krishimitra.common.ConflictException;
import com.krishimitra.common.LanguageUtil;
import com.krishimitra.dto.Dtos.*;
import com.krishimitra.entity.Farmer;
import com.krishimitra.repository.FarmerRepository;
import com.krishimitra.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final FarmerRepository farmers;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(FarmerRepository farmers, PasswordEncoder encoder, JwtService jwt) {
        this.farmers = farmers; this.encoder = encoder; this.jwt = jwt;
    }

    public AuthResponse register(RegisterRequest r) {
        if (farmers.existsByMobile(r.mobile())) throw new ConflictException("This mobile number is already registered. Please log in.");
        Farmer f = new Farmer();
        f.setName(r.name().trim()); f.setMobile(r.mobile()); f.setPasswordHash(encoder.encode(r.password()));
        f.setPreferredLanguage(LanguageUtil.normalize(r.preferredLanguage()));
        f.setVillage(r.village()); f.setDistrict(r.district()); f.setState(r.state());
        f = farmers.save(f);
        return new AuthResponse(jwt.issue(f.getId()), FarmerService.toDto(f));
    }

    public AuthResponse login(LoginRequest r) {
        Farmer f = farmers.findByMobile(r.mobile()).orElseThrow(() -> new BadCredentialsException("bad"));
        if (!encoder.matches(r.password(), f.getPasswordHash())) throw new BadCredentialsException("bad");
        return new AuthResponse(jwt.issue(f.getId()), FarmerService.toDto(f));
    }
}
