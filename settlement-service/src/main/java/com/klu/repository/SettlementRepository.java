package com.klu.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klu.entity.Settlement;

@Repository
public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    List<Settlement> findByCustomerId(Long customerId);

    Optional<Settlement> findByClaimId(Long claimId);

    List<Settlement> findByStatus(String status);
}
