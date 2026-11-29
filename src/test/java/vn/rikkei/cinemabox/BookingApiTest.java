package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.rikkei.cinemabox.booking.BookingRepository;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    @Test
    void huyVeHoanLaiGheVaChanHuyLai() throws Exception {
        int seatsBefore = showtimeRepository.findById(2L).orElseThrow().getAvailableSeats();

        String body = """
                {
                  "customerId": 2,
                  "showtimeId": 2,
                  "quantity": 2
                }
                """;

        MvcResult createRes = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long bookingId = json.get("id").asLong();

        mvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(seatsBefore, showtimeRepository.findById(2L).orElseThrow().getAvailableSeats());

        mvc.perform(post("/api/bookings/" + bookingId + "/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_STATE"));
    }

    @Test
    void datVeDongThoiKhongBanVuotSoGhe() throws Exception {
        int initialSeats = showtimeRepository.findById(7L).orElseThrow().getAvailableSeats();
        int totalThreads = initialSeats + 4;

        ExecutorService pool = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch ready = new CountDownLatch(totalThreads);
        CountDownLatch start = new CountDownLatch(1);

        String body = """
                {
                  "customerId": 2,
                  "showtimeId": 7,
                  "quantity": 1
                }
                """;

        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < totalThreads; i++) {
            Callable<Integer> task = () -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/bookings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            };
            futures.add(pool.submit(task));
        }

        ready.await();
        start.countDown();

        int createdCount = 0;
        int conflictCount = 0;
        for (Future<Integer> f : futures) {
            int status = f.get();
            if (status == 201) {
                createdCount++;
            } else if (status == 409) {
                conflictCount++;
            }
        }
        pool.shutdown();

        assertEquals(initialSeats, createdCount);
        assertEquals(4, conflictCount);
        assertEquals(0, showtimeRepository.findById(7L).orElseThrow().getAvailableSeats());
    }
}
