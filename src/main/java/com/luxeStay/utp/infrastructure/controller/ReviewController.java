package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.Review;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.ReviewRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewRepository  reviewRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository    userRepository;

    /** GET /reviews?roomTypeId=X  (público, solo publicadas) */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<Page<ReviewResponse>> list(
            @RequestParam Long roomTypeId,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(
                reviewRepository.findByRoomTypeIdAndPublishedTrue(roomTypeId, pageable)
                        .map(ReviewResponse::from));
    }

    /** POST /reviews (autenticado, reserva COMPLETED, 1 por reserva) */
    @PostMapping
    @Transactional
    public ResponseEntity<ReviewResponse> create(@Valid @RequestBody ReviewRequest req) {
        User user = currentUser();
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", req.bookingId()));

        if (!booking.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Esta reserva no te pertenece");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException("Solo puedes reseñar reservas completadas");
        }
        if (reviewRepository.existsByBookingId(req.bookingId())) {
            throw new BusinessException("Ya dejaste una reseña para esta reserva");
        }

        Review review = Review.builder()
                .booking(booking)
                .user(user)
                .roomType(booking.getRoomType())
                .rating(req.rating())
                .comment(req.comment())
                // ponytail: se publica directo — las validaciones de arriba (dueño + COMPLETED)
                // ya garantizan que el usuario realmente se alojó. Si algún día se necesita
                // moderación, quitar estas 2 líneas y agregar endpoint admin de publicación.
                .published(true)
                .publishedAt(OffsetDateTime.now())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ReviewResponse.from(reviewRepository.save(review)));
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    record ReviewRequest(
            @NotNull Long bookingId,
            @NotNull @Min(1) @Max(5) Short rating,
            @Size(max = 2000) String comment
    ) {}

    record ReviewResponse(
            Long id, Long bookingId, Long roomTypeId,
            String roomTypeName, Short rating, String comment,
            boolean published, String reviewerName, String createdAt
    ) {
        static ReviewResponse from(Review r) {
            return new ReviewResponse(
                    r.getId(), r.getBooking().getId(), r.getRoomType().getId(),
                    r.getRoomType().getName(), r.getRating(), r.getComment(),
                    r.isPublished(), r.getUser().getFullName(),
                    r.getCreatedAt() != null ? r.getCreatedAt().toString() : null
            );
        }
    }
}
