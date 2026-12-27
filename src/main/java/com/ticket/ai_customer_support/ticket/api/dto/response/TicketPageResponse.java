
package com.ticket.ai_customer_support.ticket.api.dto.response;

import java.util.List;

public record TicketPageResponse(

        List<TicketResponse> content,

        int page,

        int size,

        long totalElements,

        int totalPages,

        boolean first,

        boolean last

) {
}
