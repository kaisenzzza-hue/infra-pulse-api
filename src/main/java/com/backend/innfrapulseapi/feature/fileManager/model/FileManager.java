package com.backend.innfrapulseapi.feature.fileManager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Light reference entity ported from monolith app/fileManager/model/FileManager.java.
 *
 * The monolith @ManyToOne associations to Company and UserAuth are replaced by plain UUID columns
 * keeping the original column names.
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "file_manager")
public class FileManager {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID fileManagerId;
    private String referenceId;
    private String referenceCode;

    private String fileTitle;

    private String filePath;
    private String fileUrl;

    private String thumbnailPath;
    private String thumbnailUrl;

    private String fileType;
    private String fileExtension;
    private Integer visibleStatus;
    private Integer enableStatus;
    private Integer deletedStatus;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    private LocalDateTime updatedAt;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;
}
