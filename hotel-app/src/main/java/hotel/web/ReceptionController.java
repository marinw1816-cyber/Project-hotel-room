package hotel.web;

import hotel.reservation.ReservationService;
import hotel.reservation.ReservationStatus;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Reception page: see all reservations, confirm or cancel them and change their dates.
 * Only role RECEPTIONIST can open /reception/** (see SecurityConfig).
 * Errors of ReservationService are shown as a message on the page, never as an error page.
 */
@Controller
public class ReceptionController {

    private final ReservationService reservationService;

    public ReceptionController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** GET /reception: all reservations of all customers, oldest check-in first. */
    @GetMapping("/reception")
    public String reception(Model model) {
        model.addAttribute("reservations", reservationService.allReservations());
        model.addAttribute("statuses", ReservationStatus.values());
        return "reception";
    }

    /** POST /reception/reservations/{reservationId}/status: confirms, cancels or opens again a reservation. */
    @PostMapping("/reception/reservations/{reservationId}/status")
    public String changeStatus(@PathVariable long reservationId,
                               @RequestParam ReservationStatus status,
                               RedirectAttributes redirect) {
        try {
            reservationService.changeStatus(reservationId, status);
            redirect.addFlashAttribute("success", "Reservation " + reservationId + " is now " + status + ".");
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reception";
    }

    /** POST /reception/reservations/{reservationId}/dates: changes the dates of any reservation. */
    @PostMapping("/reception/reservations/{reservationId}/dates")
    public String changeDates(@PathVariable long reservationId,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
                              RedirectAttributes redirect) {
        try {
            reservationService.changeDatesByStaff(reservationId, checkIn, checkOut);
            redirect.addFlashAttribute("success", "Reservation " + reservationId + " changed to " + checkIn + " - " + checkOut + ".");
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reception";
    }

    /** A missing or wrong value in a form (e.g. empty date, unknown status): message instead of an error page. */
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public String badInput(RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "Please fill in all fields with valid values.");
        return "redirect:/reception";
    }
}
