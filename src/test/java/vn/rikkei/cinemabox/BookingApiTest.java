package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkei.cinemabox.booking.BookingRepository;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    void datVeThanhCongVaGiamGiaGold() throws Exception {
        int seatsBefore = showtimeRepository.findById(1L).orElseThrow().getAvailableSeats();

        String body = """
                {
                  "customerId": 1,
                  "showtimeId": 1,
                  "quantity": 2
                }
                """;

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.showtimeId").value(1))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(216000))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentRef").isNotEmpty());

        int seatsAfter = showtimeRepository.findById(1L).orElseThrow().getAvailableSeats();
        assertEquals(seatsBefore - 2, seatsAfter);
    }

    @Test
    void thanhToanBiTuChoiHoanTacDuLieu() throws Exception {
        int seatsBefore = showtimeRepository.findById(11L).orElseThrow().getAvailableSeats();
        long bookingsBefore = bookingRepository.count();

        // Suất 11 giá 130.000 * 8 vé = 1.040.000 > 1.000.000 -> FakePaymentGateway từ chối
        String body = """
                {
                  "customerId": 2,
                  "showtimeId": 11,
                  "quantity": 8
                }
                """;

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value(402))
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        int seatsAfter = showtimeRepository.findById(11L).orElseThrow().getAvailableSeats();
        assertEquals(seatsBefore, seatsAfter);
        assertEquals(bookingsBefore, bookingRepository.count());
    }

    @Test
    void khongDuGheTra409() throws Exception {
        // Suất 10 có available_seats = 0
        String body = """
                {
                  "customerId": 2,
                  "showtimeId": 10,
                  "quantity": 1
                }
                """;

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("NOT_ENOUGH_SEATS"));
    }
}
