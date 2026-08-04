package com.sentinel.auditcompliance.application.port.in;

import java.util.List;

/** RF04: gera o relatório de retenção usado para demonstrar conformidade. */
public interface GetRetentionReportUseCase {

    List<RetentionReportItem> generateReport();
}
