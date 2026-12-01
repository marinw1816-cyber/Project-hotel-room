package hotel.web;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hotel.app.HotelApplication;
import hotel.reservation.ReservationEntity;
import hotel.reservation.ReservationRepository;
import hotel.reservation.ReservationService;
import hotel.reservation.ReservationStatus;
import hotel.room.RoomEntity;
import hotel.room.RoomRepository;
import hotel.user.UserRepository;
import hotel.user.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Tests the reception page with Spring Security and the H2 test database.
 * Every test runs in a transaction that is rolled back at the end.
 */
@SpringBootTest(classes = HotelApplication.class)
@Transactional
class ReceptionControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private RoomRepository rooms;

    @Autowired
    private UserRepository users;

    @Autowired
    private UserService userService;

    private MockMvc mvc;

    private LocalDate checkIn;
    private long reservationId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // reservations first, because they point to the rooms and users
        reservations.deleteAll();
        users.deleteAll();
        rooms.deleteAll();
        userService.signUp("anna", "secret123");
        rooms.save(new RoomEntity(101, 2, new BigDecimal("80.00")));
        checkIn = LocalDate.now().plusDays(10);
        reservationId = reservationService.book("anna", 101, checkIn, checkIn.plusDays(2), 2).getReservationId();
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void pageShowsAllReservations() throws Exception {
        mvc.perform(get("/reception"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("anna")))
                .andExpect(content().string(containsString("101")))
                .andExpect(content().string(containsString("PENDING")))
                .andExpect(content().string(containsString("Change dates")));
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void confirmWorks() throws Exception {
        mvc.perform(changeStatus(reservationId, "CONFIRMED"))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("success", containsString("is now CONFIRMED")));
        assertEquals(ReservationStatus.CONFIRMED, stored().getStatus());
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void cancelAndOpenAgainWorks() throws Exception {
        mvc.perform(changeStatus(reservationId, "CANCELLED")).andExpect(redirectedUrl("/reception"));
        assertEquals(ReservationStatus.CANCELLED, stored().getStatus());

        mvc.perform(changeStatus(reservationId, "PENDING"))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("success", containsString("is now PENDING")));
        assertEquals(ReservationStatus.PENDING, stored().getStatus());
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void openAgainWhenRoomIsTakenShowsError() throws Exception {
        mvc.perform(changeStatus(reservationId, "CANCELLED"));
        userService.signUp("ben", "secret123");
        reservationService.book("ben", 101, checkIn, checkIn.plusDays(2), 1);

        mvc.perform(changeStatus(reservationId, "PENDING"))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("error", containsString("not free")));
        assertEquals(ReservationStatus.CANCELLED, stored().getStatus());
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void changeDatesWorks() throws Exception {
        LocalDate newCheckIn = checkIn.plusDays(5);
        mvc.perform(changeDates(reservationId, newCheckIn.toString(), newCheckIn.plusDays(3).toString()))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("success", containsString("Reservation " + reservationId + " changed")));
        assertEquals(newCheckIn, stored().getCheckIn());
        assertEquals(newCheckIn.plusDays(3), stored().getCheckOut());
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void changeDatesWithCheckOutBeforeCheckInShowsError() throws Exception {
        mvc.perform(changeDates(reservationId, checkIn.plusDays(3).toString(), checkIn.toString()))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("error", containsString("Check-out must be after check-in")));
        assertEquals(checkIn, stored().getCheckIn());
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void unknownReservationShowsError() throws Exception {
        mvc.perform(changeStatus(999_999L, "CONFIRMED"))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("error", containsString("not found")));
    }

    @Test
    @WithMockUser(username = "rita", roles = "RECEPTIONIST")
    void emptyOrWrongFieldShowsMessageNotErrorPage() throws Exception {
        mvc.perform(changeStatus(reservationId, "WHATEVER"))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("error", containsString("Please fill in")));
        mvc.perform(changeDates(reservationId, "", checkIn.plusDays(2).toString()))
                .andExpect(redirectedUrl("/reception"))
                .andExpect(flash().attribute("error", containsString("Please fill in")));
        assertEquals(ReservationStatus.PENDING, stored().getStatus());
    }

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void customerGets403() throws Exception {
        mvc.perform(get("/reception")).andExpect(status().isForbidden());
        mvc.perform(changeStatus(reservationId, "CONFIRMED")).andExpect(status().isForbidden());
        assertEquals(ReservationStatus.PENDING, stored().getStatus());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminGets403() throws Exception {
        mvc.perform(get("/reception")).andExpect(status().isForbidden());
    }

    private ReservationEntity stored() {
        return reservations.findById(reservationId).orElseThrow();
    }

    /** POST /reception/reservations/{id}/status with CSRF token. */
    private static RequestBuilder changeStatus(long id, String status) {
        return post("/reception/reservations/" + id + "/status").with(csrf()).param("status", status);
    }

    /** POST /reception/reservations/{id}/dates with CSRF token. */
    private static RequestBuilder changeDates(long id, String checkIn, String checkOut) {
        return post("/reception/reservations/" + id + "/dates").with(csrf())
                .param("checkIn", checkIn)
                .param("checkOut", checkOut);
    }
}
