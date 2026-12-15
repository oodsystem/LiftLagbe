package com.liftlagbe.auth.repository;

import com.liftlagbe.auth.domain.ApprovalStatus;
import com.liftlagbe.auth.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByApprovalStatus(ApprovalStatus approvalStatus);
}
