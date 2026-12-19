-- =============================================================
-- RFQ lifecycle: EXPIRED status for RFQs whose move date has passed
-- while still OPEN (see RfqExpirationScheduler).
-- =============================================================

INSERT INTO rfq_statuses (name, description) VALUES
    ('EXPIRED', 'The move date passed while the RFQ was still OPEN (no bid was accepted), so it was automatically closed to new bids');
