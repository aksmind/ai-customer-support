package com.ticket.ai_customer_support.ticket.domain.exception;

import com.ticket.ai_customer_support.ticket.domain.TicketStatus;

public class InvalidTicketStatusTransitionException extends RuntimeException {

    public InvalidTicketStatusTransitionException(
            TicketStatus currentStatus,
            TicketStatus requestedStatus) {

        super("Cannot change ticket status from "
                + currentStatus + " to " + requestedStatus);
    }
}