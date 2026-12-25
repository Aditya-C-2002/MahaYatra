-- Add optional masked last-4 suffix for traveler ID verification (never store full ID numbers)
ALTER TABLE booking_guests
    ADD COLUMN id_proof_last4 VARCHAR(4) NULL AFTER id_proof_type;
