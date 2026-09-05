package com.upi.simple.repository;

import com.upi.simple.entity.ReconciliationIssue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationIssueRepository extends JpaRepository<ReconciliationIssue, UUID> {
    List<ReconciliationIssue> findByResolvedFalseOrderByDetectedAtDesc();
}