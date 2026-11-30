package hotel.web;

import hotel.room.RoomService;
import java.math.BigDecimal;
import java.util.NoSuchElementException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin page: add, change and delete rooms.
 * Only role ADMIN can open /admin/** (see SecurityConfig).
 * Errors of RoomService are shown as a message on the page, never as an error page.
 */
@Controller
public class AdminController {

    private final RoomService roomService;

    public AdminController(RoomService roomService) {
        this.roomService = roomService;
    }

    /** GET /admin: all rooms with forms to add, change and delete. */
    @GetMapping("/admin")
    public String admin(Model model) {
        model.addAttribute("rooms", roomService.findAll());
        return "admin";
    }

    /** POST /admin/rooms: adds a new room. */
    @PostMapping("/admin/rooms")
    public String create(@RequestParam int roomNumber,
                         @RequestParam int capacity,
                         @RequestParam BigDecimal pricePerNight,
                         RedirectAttributes redirect) {
        try {
            roomService.create(roomNumber, capacity, pricePerNight);
            redirect.addFlashAttribute("success", "Room " + roomNumber + " added.");
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    /** POST /admin/rooms/{roomNumber}: changes capacity and price; the room number stays. */
    @PostMapping("/admin/rooms/{roomNumber}")
    public String update(@PathVariable int roomNumber,
                         @RequestParam int capacity,
                         @RequestParam BigDecimal pricePerNight,
                         RedirectAttributes redirect) {
        try {
            roomService.update(roomNumber, capacity, pricePerNight);
            redirect.addFlashAttribute("success", "Room " + roomNumber + " changed.");
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    /** POST /admin/rooms/{roomNumber}/delete: deletes a room without reservations. */
    @PostMapping("/admin/rooms/{roomNumber}/delete")
    public String delete(@PathVariable int roomNumber, RedirectAttributes redirect) {
        try {
            roomService.delete(roomNumber);
            redirect.addFlashAttribute("success", "Room " + roomNumber + " deleted.");
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    /** A missing or wrong value in a form (e.g. empty capacity, "abc" as price): message instead of an error page. */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public String badInput(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "Please fill in all fields with valid values.");
        return "redirect:/admin";
    }

    /** A value the database does not accept (e.g. a price with too many digits). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public String rejectedByDatabase(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "The values could not be saved. Please check them.");
        return "redirect:/admin";
    }
}
