package com.lycheetech.movingapi.rfq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically expires RFQs that are still OPEN after their move date has
 * passed (see {@link RfqService#expirePastMoveDateRfqs()}), so a customer or
 * mover never has to manually close a stale request.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RfqExpirationScheduler {

    private final RfqService rfqService;

    // Runs once a day, just after midnight, so an RFQ stays visible through
    // its entire move date and only expires the following day.
    @Scheduled(cron = "0 5 0 * * *")
    public void expirePastMoveDateRfqs() {
        int expiredCount = rfqService.expirePastMoveDateRfqs();
        if (expiredCount > 0) {
            log.info("Expired {} RFQ(s) past their move date", expiredCount);
        }
    }
}
