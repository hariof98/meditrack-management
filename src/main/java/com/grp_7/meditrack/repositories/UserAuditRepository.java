package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.UserAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserAuditRepository extends JpaRepository<UserAudit, String> {
    List<UserAudit> findByUserId(String userId);
}
