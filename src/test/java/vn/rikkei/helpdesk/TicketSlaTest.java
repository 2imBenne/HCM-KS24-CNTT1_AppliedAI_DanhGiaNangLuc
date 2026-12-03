package vn.rikkei.helpdesk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.Ticket;
import vn.rikkei.helpdesk.ticket.TicketRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketSlaTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TicketRepository ticketRepository;

    private LocalDateTime now;

    @BeforeEach
    void chuanBiDuLieu() {
        ticketRepository.deleteAll();
        now = LocalDateTime.now().withNano(0);
    }

    @ParameterizedTest
    @CsvSource({"URGENT,4", "HIGH,24", "MEDIUM,72", "LOW,168"})
    void chiTraTicketVuotSlaTheoGioTron(String priority, long slaHours) throws Exception {
        taoTicket(priority, "OPEN", slaHours);
        Ticket breach = taoTicket(priority, "OPEN", slaHours + 1);

        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(breach.getId().intValue()))
                .andExpect(jsonPath("$[0].subject").value(breach.getSubject()))
                .andExpect(jsonPath("$[0].priority").value(priority))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].createdAt").value(breach.getCreatedAt()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))))
                .andExpect(jsonPath("$[0].hoursOpen").value((int) slaHours + 1))
                .andExpect(jsonPath("$[0].slaHours").value((int) slaHours));
    }

    @Test
    void loaiResolvedVaClosedNhungVanLayInProgress() throws Exception {
        taoTicket("URGENT", "RESOLVED", 20);
        taoTicket("URGENT", "CLOSED", 20);
        Ticket breach = taoTicket("HIGH", "IN_PROGRESS", 28);

        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(breach.getId().intValue()))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));
    }

    @Test
    void sapXepTheoMucTreGiamDanRoiIdTangDan() throws Exception {
        Ticket firstTie = taoTicket("HIGH", "OPEN", 29);
        Ticket secondTie = taoTicket("URGENT", "IN_PROGRESS", 9);
        Ticket mostOverdue = taoTicket("MEDIUM", "OPEN", 82);

        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(mostOverdue.getId().intValue()))
                .andExpect(jsonPath("$[1].id").value(firstTie.getId().intValue()))
                .andExpect(jsonPath("$[2].id").value(secondTie.getId().intValue()));
    }

    @Test
    void khongCoTicketTraMangRong() throws Exception {
        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", true));
    }

    private Ticket taoTicket(String priority, String ticketStatus, long hoursOpen) {
        Ticket ticket = new Ticket();
        ticket.setCustomerEmail("sla@example.com");
        ticket.setSubject("Ticket " + priority + " " + ticketStatus + " " + hoursOpen);
        ticket.setBody("Noi dung kiem tra SLA");
        ticket.setPriority(priority);
        ticket.setStatus(ticketStatus);
        ticket.setCreatedAt(now.minusHours(hoursOpen).minusMinutes(30));
        if ("RESOLVED".equals(ticketStatus) || "CLOSED".equals(ticketStatus)) {
            ticket.setResolvedAt(now);
        }
        return ticketRepository.save(ticket);
    }
}
