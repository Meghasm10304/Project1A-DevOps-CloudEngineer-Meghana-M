CREATE INDEX idx_payments_created_at ON payments (created_at DESC, id);
CREATE INDEX idx_payments_status_created_at ON payments (status, created_at DESC, id);
CREATE INDEX idx_payments_sender_account ON payments (sender_account);
CREATE INDEX idx_payments_receiver_account ON payments (receiver_account);
