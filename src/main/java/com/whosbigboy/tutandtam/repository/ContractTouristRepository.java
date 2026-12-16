package com.whosbigboy.tutandtam.repository;

import com.whosbigboy.tutandtam.entity.ContractTourist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContractTouristRepository extends JpaRepository<ContractTourist, String> {
    List<ContractTourist> findByContractIdOrderByPositionAsc(String contractId);

    long countByContractId(String contractId);
}
