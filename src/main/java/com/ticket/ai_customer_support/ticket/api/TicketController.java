
package com.ticket.ai_customer_support.ticket.api;

import com.ticket.ai_customer_support.exception.InvalidSearchParameterException;
import com.ticket.ai_customer_support.ticket.api.dto.request.CreateTicketRequest;
import com.ticket.ai_customer_support.ticket.api.dto.request.UpdateTicketStatusRequest;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketPageResponse;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketResponse;
import com.ticket.ai_customer_support.ticket.application.TicketService;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "subject",
            "status",
            "category"
    );

    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request) {

        TicketResponse response = ticketService.createTicket(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{ticketId}")
                .buildAndExpand(response.ticketId())
                .toUri();

        return ResponseEntity
                .created(location)
                .body(response);
    }


    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketResponse> getTicketById(
            @PathVariable UUID ticketId) {

        TicketResponse response = ticketService.getTicketById(ticketId);

        return ResponseEntity.ok(response);
    }


    @GetMapping
    public ResponseEntity<TicketPageResponse> searchTickets(

            @RequestParam(required = false)
            UUID customerId,

            @RequestParam(required = false)
            TicketStatus status,

            @RequestParam(required = false)
            TicketCategory category,

            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        validateSort(pageable);

        TicketPageResponse response =
                ticketService.searchTickets(
                        customerId,
                        status,
                        category,
                        pageable
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{ticketId}/status")
    public ResponseEntity<TicketResponse> updateTicketStatus(

            @PathVariable UUID ticketId,

            @Valid @RequestBody UpdateTicketStatusRequest request
    ) {

        TicketResponse response = ticketService.updateTicketStatus(
                ticketId,
                request.status()
        );

        return ResponseEntity.ok(response);
    }

    private void validateSort(Pageable pageable) {

        pageable.getSort().forEach(order -> {

            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {

                throw new InvalidSearchParameterException(
                        "Sorting by '" + order.getProperty()
                                + "' is not supported."
                );
            }
        });
    }


}
