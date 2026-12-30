package com.backend.innfrapulseapi.feature.fileManager.repository;

import com.backend.innfrapulseapi.feature.fileManager.model.FileManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FileManagerRepository extends JpaRepository<FileManager, UUID> {
}
