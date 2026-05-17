package com.company.etl.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Audit record written to dw.ETL_RunLog (pre-session SQL step FR-MT-03).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EtlRunLog {

    private String runId;
    private String mappingName;
    private LocalDateTime startTime;
    private String status;
}
