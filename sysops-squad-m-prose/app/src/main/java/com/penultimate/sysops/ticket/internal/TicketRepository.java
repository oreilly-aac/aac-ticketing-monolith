package com.penultimate.sysops.ticket.internal;

import com.penultimate.sysops.ticket.TicketStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface TicketRepository extends JpaRepository<TicketEntity, Long> {

    List<TicketEntity> findAllByOrderByCreatedAtDescIdDesc();

    List<TicketEntity> findByStatusOrderByCreatedAtAscIdAsc(TicketStatus status);
}
