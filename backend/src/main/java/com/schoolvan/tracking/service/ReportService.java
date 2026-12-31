package com.schoolvan.tracking.service;

import com.schoolvan.tracking.dto.OperationsDtos.DriverReportRow;
import com.schoolvan.tracking.dto.OperationsDtos.RouteReportRow;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.RideStatus;
import com.schoolvan.tracking.repository.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final DriverRepository driverRepository;
    private final VanRepository vanRepository;
    private final RouteRepository routeRepository;
    private final RouteStopRepository stopRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final RideRepository rideRepository;

    public ReportService(
            DriverRepository driverRepository,
            VanRepository vanRepository,
            RouteRepository routeRepository,
            RouteStopRepository stopRepository,
            StudentRouteRepository studentRouteRepository,
            RideRepository rideRepository
    ) {
        this.driverRepository = driverRepository;
        this.vanRepository = vanRepository;
        this.routeRepository = routeRepository;
        this.stopRepository = stopRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.rideRepository = rideRepository;
    }

    @Transactional(readOnly = true)
    public List<DriverReportRow> driverReport() {
        List<Ride> rides = rideRepository.findAllWithDetails();
        Map<Long, List<Ride>> byDriver = rides.stream().collect(Collectors.groupingBy(r -> r.getDriver().getId()));
        Map<Long, Van> vanByDriver = vanRepository.findAllWithDriver().stream()
                .filter(v -> v.getAssignedDriver() != null)
                .collect(Collectors.toMap(v -> v.getAssignedDriver().getId(), v -> v, (a, b) -> a));

        return driverRepository.findAllWithUser().stream().map(d -> {
            List<Ride> dr = byDriver.getOrDefault(d.getId(), List.of());
            long completed = dr.stream().filter(r -> r.getStatus() == RideStatus.COMPLETED).count();
            Van van = vanByDriver.get(d.getId());
            return new DriverReportRow(
                    d.getId(), d.getUser().getFullName(), d.isActive(),
                    van == null ? null : van.getRegistrationNumber(),
                    dr.size(), completed, d.getAverageRating(), d.getRatingCount()
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<RouteReportRow> routeReport() {
        List<Ride> rides = rideRepository.findAllWithDetails();
        Map<Long, Long> rideCountByRoute = rides.stream()
                .collect(Collectors.groupingBy(r -> r.getRoute().getId(), Collectors.counting()));

        return routeRepository.findAllWithAssignments().stream().map(r -> {
            long assignedStudents = studentRouteRepository.countByRouteIdAndActiveTrue(r.getId());
            int stopCount = stopRepository.findByRouteIdOrderByStopOrderAsc(r.getId()).size();
            return new RouteReportRow(
                    r.getId(), r.getRouteCode(), r.getName(), r.getApprovalStatus(),
                    r.getVan() == null ? null : r.getVan().getRegistrationNumber(),
                    r.getVan() == null ? null : r.getVan().getCapacity(),
                    assignedStudents, stopCount, r.getTotalDistanceMeters(), r.getEstimatedDurationSeconds(),
                    rideCountByRoute.getOrDefault(r.getId(), 0L)
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public String exportDriverReportCsv() {
        StringBuilder sb = new StringBuilder("Driver ID,Name,Active,Assigned Van,Total Rides,Completed Rides,Avg Rating,Reviews\n");
        for (DriverReportRow r : driverReport()) {
            sb.append(r.driverId()).append(',')
              .append(csv(r.driverName())).append(',')
              .append(r.active()).append(',')
              .append(csv(r.assignedVanReg())).append(',')
              .append(r.totalRides()).append(',')
              .append(r.completedRides()).append(',')
              .append(r.averageRating()).append(',')
              .append(r.ratingCount()).append('\n');
        }
        return sb.toString();
    }

    // Mitigates CSV formula injection in spreadsheet tools
    private static String csv(String value) {
        if (value == null) return "";
        String s = value;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
