package com.example.demo.claims;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class DamagedClaimDesk extends ClaimDesk {
    public String type() { return "DAMAGED"; }
    protected ClaimProcessor createProcessor() { return new DamagedClaim(); }
}
