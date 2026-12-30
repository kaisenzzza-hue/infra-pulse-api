package com.backend.innfrapulseapi.feature.userDepartment.repository;

import com.backend.innfrapulseapi.feature.userDepartment.model.UserDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserDepartmentRepository extends JpaRepository<UserDepartment, UUID> {
}
