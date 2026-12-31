package com.schoolvan.tracking.security;

import com.schoolvan.tracking.entity.Enums.Role;
import com.schoolvan.tracking.entity.Enums.UserStatus;
import com.schoolvan.tracking.entity.Ride;
import com.schoolvan.tracking.entity.User;
import com.schoolvan.tracking.repository.ParentStudentRepository;
import com.schoolvan.tracking.repository.RideRepository;
import com.schoolvan.tracking.repository.UserRepository;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP CONNECT frames via JWT and enforces topic-level authorization
 * on SUBSCRIBE frames so unrelated parents can never subscribe to another student's ride.
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern RIDE_TOPIC_PATTERN = Pattern.compile("^/topic/rides/(\\d+)(/.*)?$");

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RideRepository rideRepository;
    private final ParentStudentRepository parentStudentRepository;

    public StompAuthChannelInterceptor(
            JwtService jwtService,
            UserRepository userRepository,
            RideRepository rideRepository,
            ParentStudentRepository parentStudentRepository
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.rideRepository = rideRepository;
        this.parentStudentRepository = parentStudentRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("Missing WebSocket JWT authorization header");
            }
            String token = authHeader.substring(7).trim();
            if (!jwtService.isValid(token)) {
                throw new AccessDeniedException("Invalid or expired WebSocket JWT");
            }
            Long userId = jwtService.extractUserId(token);
            User user = userRepository.findById(userId)
                    .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                    .orElseThrow(() -> new AccessDeniedException("User account is not active"));

            UserPrincipal principal = new UserPrincipal(user);
            accessor.setUser(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            if (destination == null) {
                throw new AccessDeniedException("Subscription destination required");
            }
            if (!(accessor.getUser() instanceof UsernamePasswordAuthenticationToken tokenAuth)
                    || !(tokenAuth.getPrincipal() instanceof UserPrincipal principal)) {
                throw new AccessDeniedException("Unauthenticated WebSocket subscription");
            }

            if (destination.startsWith("/user/queue/")) {
                return message;
            }
            if (destination.startsWith("/topic/admin/")) {
                if (principal.getRole() != Role.ADMIN) {
                    throw new AccessDeniedException("Admin role required for this topic");
                }
                return message;
            }
            Matcher rideMatcher = RIDE_TOPIC_PATTERN.matcher(destination);
            if (rideMatcher.matches()) {
                long rideId = Long.parseLong(rideMatcher.group(1));
                authorizeRideSubscription(principal, rideId);
                return message;
            }
            throw new AccessDeniedException("Unauthorized subscription topic: " + destination);
        }

        return message;
    }

    private void authorizeRideSubscription(UserPrincipal principal, long rideId) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        Optional<Ride> optRide = rideRepository.findByIdWithDetails(rideId);
        if (optRide.isEmpty()) {
            throw new AccessDeniedException("Ride not found");
        }
        Ride ride = optRide.get();
        if (principal.getRole() == Role.DRIVER) {
            if (!ride.getDriver().getUser().getId().equals(principal.getUserId())) {
                throw new AccessDeniedException("Driver is not assigned to this ride");
            }
            return;
        }
        if (principal.getRole() == Role.PARENT) {
            if (!parentStudentRepository.isParentAuthorizedForRoute(principal.getUserId(), ride.getRoute().getId())) {
                throw new AccessDeniedException("Parent is not linked to any student on this ride");
            }
            return;
        }
        throw new AccessDeniedException("Unauthorized");
    }
}
