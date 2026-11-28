package com.klu.dto;

import com.klu.entity.Settlement;

public class SettlementDetailsResponse {

    private Settlement settlement;
    private ClaimDTO claim;
    private CustomerDTO customer;

    public SettlementDetailsResponse() {
    }

    public SettlementDetailsResponse(Settlement settlement, ClaimDTO claim, CustomerDTO customer) {
        this.settlement = settlement;
        this.claim = claim;
        this.customer = customer;
    }

    public Settlement getSettlement() {
        return settlement;
    }

    public void setSettlement(Settlement settlement) {
        this.settlement = settlement;
    }

    public ClaimDTO getClaim() {
        return claim;
    }

    public void setClaim(ClaimDTO claim) {
        this.claim = claim;
    }

    public CustomerDTO getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerDTO customer) {
        this.customer = customer;
    }
}
