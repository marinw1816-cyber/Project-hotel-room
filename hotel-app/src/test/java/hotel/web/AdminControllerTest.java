package hotel.web;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hotel.app.HotelApplication;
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
 * Tests the admin page with Spring Security and the H2 test database.
 * Every test runs in a transaction that is rolled back at the end.
 */
@SpringBootTest(classes = HotelApplication.class)
@Transactional
class AdminControllerTest {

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

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // reservations first, because they point to the rooms and users
        reservations.deleteAll();
        users.deleteAll();
        rooms.deleteAll();
        userService.signUp("anna", "secret123");
        rooms.save(new RoomEntity(101, 2, new BigDecimal("80.00")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void pageShowsTheRooms() throws Exception {
        mvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("101")))
                .andExpect(content().string(containsString("Add room")))
                .andExpect(content().string(containsString("Delete")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void addRoomWorks() throws Exception {
        mvc.perform(addRoom("102", "4", "120.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("success", containsString("Room 102 added")));

        RoomEntity stored = rooms.findById(102).orElseThrow();
        assertEquals(4, stored.getCapacity());
        assertEquals(0, new BigDecimal("120.00").compareTo(stored.getPricePerNight()));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void addExistingRoomNumberShowsError() throws Exception {
        mvc.perform(addRoom("101", "4", "120.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("already exists")));
        assertEquals(2, rooms.findById(101).orElseThrow().getCapacity());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void addRoomWithInvalidCapacityShowsError() throws Exception {
        mvc.perform(addRoom("102", "0", "120.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("Capacity must be positive")));
        assertFalse(rooms.existsById(102));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void emptyOrWrongFieldShowsMessageNotErrorPage() throws Exception {
        mvc.perform(addRoom("102", "", "120.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("Please fill in")));
        mvc.perform(post("/admin/rooms/101").with(csrf()).param("capacity", "2").param("pricePerNight", "abc"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("Please fill in")));
        assertFalse(rooms.existsById(102));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void updateChangesCapacityAndPrice() throws Exception {
        mvc.perform(post("/admin/rooms/101").with(csrf()).param("capacity", "3").param("pricePerNight", "95.50"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("success", containsString("Room 101 changed")));

        RoomEntity stored = rooms.findById(101).orElseThrow();
        assertEquals(3, stored.getCapacity());
        assertEquals(0, new BigDecimal("95.50").compareTo(stored.getPricePerNight()));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void capacityBelowGuestsOfAReservationShowsErrorAndCapacityStays() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        reservationService.book("anna", 101, checkIn, checkIn.plusDays(2), 2);

        mvc.perform(post("/admin/rooms/101").with(csrf()).param("capacity", "1").param("pricePerNight", "80.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("capacity cannot be lower")));
        assertEquals(2, rooms.findById(101).orElseThrow().getCapacity());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void capacityCanBeLoweredWhenTheReservationIsCancelled() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        long id = reservationService.book("anna", 101, checkIn, checkIn.plusDays(2), 2).getReservationId();
        reservationService.changeStatus(id, ReservationStatus.CANCELLED);

        mvc.perform(post("/admin/rooms/101").with(csrf()).param("capacity", "1").param("pricePerNight", "80.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("success", containsString("Room 101 changed")));
        assertEquals(1, rooms.findById(101).orElseThrow().getCapacity());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteRoomWithoutReservationsWorks() throws Exception {
        mvc.perform(post("/admin/rooms/101/delete").with(csrf()))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("success", containsString("Room 101 deleted")));
        assertFalse(rooms.existsById(101));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deleteRoomWithReservationShowsErrorAndRoomStays() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        reservationService.book("anna", 101, checkIn, checkIn.plusDays(2), 2);

        mvc.perform(post("/admin/rooms/101/delete").with(csrf()))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("has reservations")));
        assertTrue(rooms.existsById(101));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void priceTooLargeForTheDatabaseShowsMessageNotErrorPage() throws Exception {
        mvc.perform(addRoom("102", "2", "123456789012.00"))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", containsString("could not be saved")));
    }

    @Test
    @WithMockUser(username = "anna", roles = "CUSTOMER")
    void customerGets403() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
        mvc.perform(addRoom("102", "2", "80.00")).andExpect(status().isForbidden());
        assertFalse(rooms.existsById(102));
    }

    /** POST /admin/rooms with CSRF token. */
    private static RequestBuilder addRoom(String roomNumber, String capacity, String pricePerNight) {
        return post("/admin/rooms").with(csrf())
                .param("roomNumber", roomNumber)
                .param("capacity", capacity)
                .param("pricePerNight", pricePerNight);
    }
}
