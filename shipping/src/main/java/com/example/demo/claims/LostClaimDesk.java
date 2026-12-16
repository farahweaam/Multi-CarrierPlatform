package com.example.demo.claims;

import org.springframework.stereotype.Component;

@Component
public class LostClaimDesk extends ClaimDesk {
    public String type() { return "LOST"; }
    protected ClaimProcessor createProcessor() { return new LostClaim(); }
}
