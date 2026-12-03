package vn.rikkei.helpdesk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.Ticket;
import vn.rikkei.helpdesk.ticket.TicketRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketAssignmentTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Test
    void phanCongTicketOpenVaLuuEmailChuThuong() throws Exception {
        Ticket ticket = taoTicket("OPEN");

        mvc.perform(post("/api/tickets/{id}/assign", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"CS5@HELPDESK.VN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId().intValue()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs5@helpdesk.vn"));

        mvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs5@helpdesk.vn"));
    }

    @Test
    void doiNguoiPhuTrachGiuNguyenInProgress() throws Exception {
        Ticket ticket = taoTicket("IN_PROGRESS");

        mvc.perform(post("/api/tickets/{id}/assign", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"CS9@HELPDESK.VN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs9@helpdesk.vn"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"assignee\":null}", "{\"assignee\":\"\"}",
            "{\"assignee\":\"   \"}", "{\"assignee\":\"not-an-email\"}"})
    void tuChoiEmailKhongHopLe(String body) throws Exception {
        Ticket ticket = taoTicket("OPEN");

        mvc.perform(post("/api/tickets/{id}/assign", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("assignee"));
    }

    @Test
    void phanCongTicketKhongTonTaiTra404() throws Exception {
        mvc.perform(post("/api/tickets/{id}/assign", -1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs5@helpdesk.vn\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"RESOLVED", "CLOSED"})
    void tuChoiPhanCongTicketDaXuLy(String ticketStatus) throws Exception {
        Ticket ticket = taoTicket(ticketStatus);

        mvc.perform(post("/api/tickets/{id}/assign", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs5@helpdesk.vn\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("INVALID_STATE"));

        mvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(ticketStatus))
                .andExpect(jsonPath("$.assignee").value("cs1@helpdesk.vn"));
    }

    private Ticket taoTicket(String ticketStatus) {
        Ticket ticket = new Ticket();
        ticket.setCustomerEmail("assignment@example.com");
        ticket.setSubject("Ticket kiem tra phan cong");
        ticket.setBody("Noi dung kiem tra phan cong");
        ticket.setPriority("HIGH");
        ticket.setStatus(ticketStatus);
        ticket.setAssignee("cs1@helpdesk.vn");
        ticket.setCreatedAt(LocalDateTime.now().minusHours(1));
        if ("RESOLVED".equals(ticketStatus) || "CLOSED".equals(ticketStatus)) {
            ticket.setResolvedAt(LocalDateTime.now());
        }
        return ticketRepository.save(ticket);
    }
}
