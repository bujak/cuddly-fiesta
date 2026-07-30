package com.example.complaints.repository;

import com.example.complaints.domain.Complaint;
import com.example.complaints.domain.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    List<Complaint> findByStatusOrderByCreatedAtDesc(ComplaintStatus status);

    List<Complaint> findByOrderNumberIn(Collection<String> orderNumbers);

    List<Complaint> findByOrderNumber(String orderNumber);
}
