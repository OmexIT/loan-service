package com.kifiya.assetfinance.loan.task;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.system.SystemProcess;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.repository.LoanRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Example of a scheduled task that uses the @SystemProcess annotation with
 * auditable entities.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditableScheduledTask {

    private final LoanRepository loanRepository;

    /**
     * Example of a scheduled task that updates loans. The @SystemProcess
     * annotation ensures that the "system" user is set in the security context,
     * which will be used by the auditing functionality to set the lastModifiedBy
     * field.
     * 
     * This task runs daily at midnight.
     */
    @Scheduled(cron = "0 0 0 * * ?")
    @SystemProcess
    @Transactional
    public void updateOverdueLoans() {
        log.info("Running scheduled task to update overdue loans");

        // Find loans that are past their maturity date and still active
        List<Loan> overdueLoans = loanRepository.findByMaturityDateBeforeAndStatus(
                LocalDate.now(), LoanStatus.ACTIVE.name());

        log.info("Found {} overdue loans", overdueLoans.size());

        for (Loan loan : overdueLoans) {
            loan.setStatus(LoanStatus.OVERDUE);
            loanRepository.save(loan);

            log.info("Updated loan {} to OVERDUE status", loan.getId());
            log.info("Audit information - Last modified by: {}, Last modified on: {}",
                    loan.getLastModifiedBy(), loan.getLastModifiedOn());
        }

        log.info("Completed overdue loans update task");
    }
}
