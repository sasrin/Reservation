import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReservationService {
    private static final List<Reservation> reservations = new ArrayList<>();
    
    public static boolean addReservation(Reservation reservation) {
        if (reservationExists(reservation.getReservationNumber())) {
            return false;
        }
        
        if (reservation.getCheckInDate().isAfter(reservation.getCheckOutDate()) || 
            reservation.getCheckInDate().isEqual(reservation.getCheckOutDate())) {
            return false;
        }
        
        if (reservation.getCheckInDate().isBefore(LocalDate.now())) {
            return false;
        }
        
        reservations.add(reservation);
        return true;
    }
    
    public static Optional<Reservation> getReservation(String reservationNumber) {
        return reservations.stream()
                .filter(r -> r.getReservationNumber().equals(reservationNumber))
                .findFirst();
    }
    
    public static boolean reservationExists(String reservationNumber) {
        return reservations.stream()
                .anyMatch(r -> r.getReservationNumber().equals(reservationNumber));
    }
    
    public static List<Reservation> getAllReservations() {
        return new ArrayList<>(reservations);
    }
    
    public static boolean deleteReservation(String reservationNumber) {
        return reservations.removeIf(r -> r.getReservationNumber().equals(reservationNumber));
    }
}
