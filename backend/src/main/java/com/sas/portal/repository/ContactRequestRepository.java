package com.sas.portal.repository;

import com.sas.portal.model.ContactRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContactRequestRepository extends JpaRepository<ContactRequest, String> {

    long countByStatus(String status);
}
