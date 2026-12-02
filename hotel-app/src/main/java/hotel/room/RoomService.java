package hotel.room;

import hotel.reservation.ReservationRepository;
import hotel.reservation.ReservationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rules for rooms, used by the REST API (RoomController) and the admin page (AdminController).
 *
 * Errors, like in ReservationService:
 * IllegalArgumentException = invalid values (room number, capacity, price),
 * IllegalStateException = not possible now (room number exists, room has reservations,
 *                         capacity lower than the guests of a reservation),
 * NoSuchElementException = room not found.
 */
@Service
@Transactional
public class RoomService {

    private final RoomRepository rooms;
    private final ReservationRepository reservations;

    public RoomService(RoomRepository rooms, ReservationRepository reservations) {
        this.rooms = rooms;
        this.reservations = reservations;
    }

    /** All rooms, lowest room number first. */
    @Transactional(readOnly = true)
    public List<RoomEntity> findAll() {
        return rooms.findAll(Sort.by("roomNumber"));
    }

    @Transactional(readOnly = true)
    public RoomEntity find(int roomNumber) {
        return rooms.findById(roomNumber)
                .orElseThrow(() -> new NoSuchElementException("Room " + roomNumber + " not found"));
    }

    /** Creates a new room. The room number is set by the admin and must not exist yet. */
    public RoomEntity create(Integer roomNumber, Integer capacity, BigDecimal pricePerNight) {
        if (roomNumber == null || roomNumber <= 0) {
            throw new IllegalArgumentException("Room number must be positive");
        }
        validate(capacity, pricePerNight);
        if (rooms.existsById(roomNumber)) {
            throw new IllegalStateException("Room " + roomNumber + " already exists");
        }
        // saveAndFlush: a value the database rejects fails here, inside this call
        return rooms.saveAndFlush(new RoomEntity(roomNumber, capacity, pricePerNight));
    }

    /**
     * Changes capacity and price. The room number is never changed.
     * The capacity cannot be lower than the guests of an active reservation that is not over yet.
     */
    public RoomEntity update(int roomNumber, Integer capacity, BigDecimal pricePerNight) {
        // write lock, like in delete: no booking of this room can slip in between the check and the change
        RoomEntity room = rooms.findByIdForUpdate(roomNumber)
                .orElseThrow(() -> new NoSuchElementException("Room " + roomNumber + " not found"));
        validate(capacity, pricePerNight);
        int maxGuests = reservations.maxGuestsOfOpenReservations(roomNumber, LocalDate.now(), ReservationStatus.CANCELLED);
        if (capacity < maxGuests) {
            throw new IllegalStateException("Room " + roomNumber + " has a reservation for " + maxGuests
                    + " guests, the capacity cannot be lower");
        }
        room.setCapacity(capacity);
        room.setPricePerNight(pricePerNight);
        return rooms.saveAndFlush(room);
    }

    /** Deletes the room, but only if it has no reservations (also no cancelled ones). */
    public void delete(int roomNumber) {
        // write lock: no booking of this room can slip in between the check and the delete
        RoomEntity room = rooms.findByIdForUpdate(roomNumber)
                .orElseThrow(() -> new NoSuchElementException("Room " + roomNumber + " not found"));
        if (reservations.existsByRoomRoomNumber(roomNumber)) {
            throw new IllegalStateException("Room " + roomNumber + " has reservations and cannot be deleted");
        }
        rooms.delete(room);
    }

    /** Rules for a room: capacity > 0, price >= 0. */
    private static void validate(Integer capacity, BigDecimal pricePerNight) {
        if (capacity == null || capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        if (pricePerNight == null || pricePerNight.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price must not be negative");
        }
    }
}
