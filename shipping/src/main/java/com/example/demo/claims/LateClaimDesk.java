package com.example.demo.claims;

import com.example.demo.model.*;
import org.springframework.stereotype.Component;

@Component
public class LateClaimDesk extends ClaimDesk {
    public String type() { return "LATE"; }
    protected ClaimProcessor createProcessor() { return new LateClaim(); }
}
