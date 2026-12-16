package ru.practicum.shareit.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("select b from Booking b join fetch b.item "
            + "where ((b.item.owner.id = ?1 and ?2 = true) or (b.booker.id = ?1 and ?2 = false)) "
            + "and (?3 = 'ALL' "
            + "or (?3 = 'CURRENT' and b.start <= ?4 and b.end > ?4) "
            + "or (?3 = 'PAST' and b.end <= ?4) "
            + "or (?3 = 'FUTURE' and b.start > ?4) "
            + "or (?3 = 'WAITING' and b.status = ru.practicum.shareit.booking.BookingStatus.WAITING) "
            + "or (?3 = 'REJECTED' and b.status = ru.practicum.shareit.booking.BookingStatus.REJECTED)) "
            + "order by b.start desc, b.id desc")
    List<Booking> findByUserAndState(long userId, boolean forOwner, String state, LocalDateTime now);

    @Query(value = "select b.* from bookings b join ("
            + "select item_id, max(start_date) as start_date from bookings "
            + "where item_id in (?1) and status = 'APPROVED' and start_date <= ?2 group by item_id "
            + "union all "
            + "select item_id, min(start_date) as start_date from bookings "
            + "where item_id in (?1) and status = 'APPROVED' and start_date > ?2 group by item_id"
            + ") closest on b.item_id = closest.item_id and b.start_date = closest.start_date "
            + "where b.status = 'APPROVED' order by b.start_date desc, b.id desc", nativeQuery = true)
    List<Booking> findNearestApprovedBookings(Collection<Long> itemIds, LocalDateTime now);

    boolean existsByItem_IdAndBooker_IdAndStatusAndEndLessThanEqual(long itemId, long bookerId,
                                                                   BookingStatus status, LocalDateTime end);
}
