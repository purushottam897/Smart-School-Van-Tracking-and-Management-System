package com.schoolvan.tracking;

import static org.junit.jupiter.api.Assertions.*;

import com.schoolvan.tracking.entity.Student;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.security.RateLimitService;
import com.schoolvan.tracking.service.AuthService;
import com.schoolvan.tracking.service.GoogleMapsService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DomainSecurityUnitTest {

    @Test
    void parentContactVerificationMatchesPrimaryAndSecondarySafely() {
        Student s = new Student();
        s.setExpectedParentEmail("Mom@Example.com");
        s.setExpectedParentMobile("+91 98765-43210");
        s.setSecondaryParentEmail("dad@example.com");
        s.setSecondaryParentMobile("+919123456789");

        assertTrue(AuthService.matchesAuthorizedParent(s, "mom@example.com", "9876543210"));
        assertTrue(AuthService.matchesAuthorizedParent(s, "mom@example.com", "919876543210"));
        assertTrue(AuthService.matchesAuthorizedParent(s, "dad@example.com", "919123456789"));
        assertFalse(AuthService.matchesAuthorizedParent(s, "mom@example.com", "919999999999"));
        assertFalse(AuthService.matchesAuthorizedParent(s, "stranger@example.com", "9876543210"));
    }

    @Test
    void rateLimiterBlocksExcessRequests() {
        RateLimitService limiter = new RateLimitService();
        limiter.checkAllowed("test-ip", 2);
        limiter.checkAllowed("test-ip", 2);
        ApiException ex = assertThrows(ApiException.class, () -> limiter.checkAllowed("test-ip", 2));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatus());
    }

    @Test
    void haversineComputesReasonableUrbanDistance() {
        // ~1.1 km between two latitude points separated by 0.01 deg
        double dist = GoogleMapsService.haversineMeters(10.0, 76.0, 10.01, 76.0);
        assertTrue(dist > 1050 && dist < 1150, "Expected ~1112m, got " + dist);
    }
}
