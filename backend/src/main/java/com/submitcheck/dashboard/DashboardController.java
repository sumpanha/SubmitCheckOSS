package com.submitcheck.dashboard;

import com.submitcheck.analysis.AnalysisDtos;
import com.submitcheck.analysis.AnalysisService;
import com.submitcheck.assignments.AssignmentDto;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.auth.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final AssignmentService assignmentService;
    private final AnalysisService analysisService;

    public DashboardController(AssignmentService assignmentService, AnalysisService analysisService) {
        this.assignmentService = assignmentService;
        this.analysisService = analysisService;
    }

    public record DashboardSummaryDto(
            int totalAssignments,
            int analyzedAssignments,
            int totalReports,
            List<AssignmentDto> recentAssignments,
            List<AssignmentDto> upcomingDeadlines,
            List<AnalysisDtos.AnalysisSummaryDto> recentReports
    ) {}

    @GetMapping
    public DashboardSummaryDto getDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        List<AssignmentDto> allAssignments = assignmentService.listForUser(principal.id());
        List<AnalysisDtos.AnalysisSummaryDto> allReports = analysisService.listForUser(principal.id());

        Instant now = Instant.now();
        List<AssignmentDto> upcoming = allAssignments.stream()
                .filter(a -> a.dueDate() != null && a.dueDate().isAfter(now))
                .sorted(Comparator.comparing(AssignmentDto::dueDate))
                .limit(5)
                .toList();

        int analyzedCount = (int) allAssignments.stream()
                .filter(a -> a.status().name().equals("ANALYZED") || a.status().name().equals("SUBMITTED"))
                .count();

        return new DashboardSummaryDto(
                allAssignments.size(),
                analyzedCount,
                allReports.size(),
                allAssignments.stream().limit(6).toList(),
                upcoming,
                allReports.stream().limit(6).toList()
        );
    }
}
