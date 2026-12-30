package com.backend.innfrapulseapi.feature.userAuth.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public record UserAuthFilterDto(String search,

                                List<UUID> userPositionIds,
                                List<UUID> userDepartmentIds,
                                List<String> accountNumbers,
                                List<String> usernames,
                                Integer operationActiveStatus,
                                Integer activeStatus,
                                Integer enableStatus,
                                List<String> requestFields,
                                List<Map<String, String>> sorting,

                                // EXPORT FILE
                                String fileName,
                                Integer exportFileStatus, // 1 = CSV, 2 = EXCEL, 3 = PDF
                                Integer exportDestinationStatus // 1=Drop File, 2=Drop File with Password, 3=Send to Mail, 4=Send to Telegram
){ }
