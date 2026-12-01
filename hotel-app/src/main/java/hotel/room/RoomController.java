package hotel.room;

import java.net.URI;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** REST API for rooms (admin room CRUD). The rules are in RoomService. */
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    /** GET /api/rooms -> 200 with all rooms. */
    @GetMapping
    public List<RoomDto> getAll() {
        return roomService.findAll().stream().map(RoomDto::from).toList();
    }

    /** GET /api/rooms/{roomNumber} -> 200, or 404. */
    @GetMapping("/{roomNumber}")
    public RoomDto getOne(@PathVariable int roomNumber) {
        return RoomDto.from(call(() -> roomService.find(roomNumber)));
    }

    /** POST /api/rooms -> 201 with Location header, 409 if the number exists, 400 if values are invalid. */
    @PostMapping
    public ResponseEntity<RoomDto> create(@RequestBody RoomDto body) {
        RoomEntity saved = call(() -> roomService.create(body.roomNumber(), body.capacity(), body.pricePerNight()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{roomNumber}")
                .buildAndExpand(saved.getRoomNumber())
                .toUri();
        return ResponseEntity.created(location).body(RoomDto.from(saved));
    }

    /** PUT /api/rooms/{roomNumber} -> 200, 404, or 400. The room number comes from the URL and is never changed. */
    @PutMapping("/{roomNumber}")
    public RoomDto update(@PathVariable int roomNumber, @RequestBody RoomDto body) {
        return RoomDto.from(call(() -> roomService.update(roomNumber, body.capacity(), body.pricePerNight())));
    }

    /** DELETE /api/rooms/{roomNumber} -> 204, 404, or 409 if the room has reservations. */
    @DeleteMapping("/{roomNumber}")
    public ResponseEntity<Void> delete(@PathVariable int roomNumber) {
        call(() -> {
            roomService.delete(roomNumber);
            return null;
        });
        return ResponseEntity.noContent().build();
    }

    /** Runs a RoomService call and turns its errors into 400, 409 or 404 with the same message. */
    private static <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
    }
}
