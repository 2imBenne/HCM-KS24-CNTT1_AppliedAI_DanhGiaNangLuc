package vn.rikkei.helpdesk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.CreateTicketRequest;
import vn.rikkei.helpdesk.ticket.TicketRepository;
import vn.rikkei.helpdesk.ticket.TicketResponse;
import vn.rikkei.helpdesk.ticket.TicketService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketStatsTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketService ticketService;

    @Test
    void thongKeDungDuLieuMau() throws Exception {
        mvc.perform(get("/api/tickets/stats"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "total": 4,
                          "byStatus": {"OPEN": 2, "IN_PROGRESS": 1, "RESOLVED": 1, "CLOSED": 0},
                          "byPriority": {"LOW": 1, "MEDIUM": 1, "HIGH": 1, "URGENT": 1}
                        }
                        """, true));
    }

    @Test
    void khongCoTicketVanTraDuKhoaBangKhong() throws Exception {
        ticketRepository.deleteAll();

        mvc.perform(get("/api/tickets/stats"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "total": 0,
                          "byStatus": {"OPEN": 0, "IN_PROGRESS": 0, "RESOLVED": 0, "CLOSED": 0},
                          "byPriority": {"LOW": 0, "MEDIUM": 0, "HIGH": 0, "URGENT": 0}
                        }
                        """, true));
    }

    @Test
    void thongKePhanAnhTicketMoiVaThayDoiTrangThai() throws Exception {
        ticketRepository.deleteAll();
        TicketResponse ticket = ticketService.create(new CreateTicketRequest(
                "stats@example.com", "Yeu cau khan cap", "Can ho tro ngay", "URGENT"));
        ticketService.assign(ticket.id(), "cs5@helpdesk.vn");
        ticketService.create(new CreateTicketRequest(
                "stats2@example.com", "Yeu cau uu tien cao", "Can kiem tra don hang", "HIGH"));

        mvc.perform(get("/api/tickets/stats"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "total": 2,
                          "byStatus": {"OPEN": 1, "IN_PROGRESS": 1, "RESOLVED": 0, "CLOSED": 0},
                          "byPriority": {"LOW": 0, "MEDIUM": 0, "HIGH": 1, "URGENT": 1}
                        }
                        """, true));
    }
}
