
CREATE TABLE tickets (
    ticket_id UUID NOT NULL,
    customer_id UUID NOT NULL,

    subject VARCHAR(150) NOT NULL,
    description VARCHAR(5000) NOT NULL,

    category VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL,

    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,

    version BIGINT NOT NULL,

    CONSTRAINT pk_tickets PRIMARY KEY (ticket_id),

    CONSTRAINT tickets_category_check
        CHECK (category IN (
            'PAYMENT',
            'ACCOUNT',
            'CARD',
            'REFUND',
            'OTHER'
        )),

    CONSTRAINT tickets_priority_check
        CHECK (priority IN (
            'LOW',
            'NORMAL',
            'HIGH',
            'URGENT'
        )),

    CONSTRAINT tickets_status_check
        CHECK (status IN (
            'OPEN',
            'IN_PROGRESS',
            'WAITING_FOR_CUSTOMER',
            'RESOLVED',
            'CLOSED'
        ))
);

CREATE INDEX idx_tickets_customer_created_at
    ON tickets (customer_id, created_at);

CREATE INDEX idx_tickets_status_created_at
    ON tickets (status, created_at);
