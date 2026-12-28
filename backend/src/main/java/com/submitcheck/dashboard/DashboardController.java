package com.submitcheck.dashboard;

import com.submitcheck.analysis.AnalysisDtos;
import com.submitcheck.analysis.AnalysisService;
import com.submitcheck.assignments.AssignmentDto;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.auth.UserPrincipal;
import com.submitcheck.groups.GroupDtos;
import com.submitcheck.groups.GroupService;
import com.submitcheck.tasks.TaskDtos;
import com.submitcheck.tasks.TaskService;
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
    private final GroupService groupService;
    private final TaskService taskService;

    public DashboardController(
            AssignmentService assignmentService,
            AnalysisService analysisService,
            GroupService groupService,
            TaskService taskService
    ) {
        this.assignmentService = assignmentService;
        this.analysisService = analysisService;
        this.groupService = groupService;
        this.taskService = taskService;
    }

    public record DashboardSummaryDto(
            int totalAssignments,
            int analyzedAssignments,
            int totalReports,
            int activeGroupCount,
            int openMyTasksCount,
            List<AssignmentDto> recentAssignments,
            List<AssignmentDto> upcomingDeadlines,
            List<AnalysisDtos.AnalysisSummaryDto> recentReports,
            List<GroupDtos.ProjectGroupDto> activeGroups,
            List<TaskDtos.TaskDto> myTasks
    ) {}

    @GetMapping
    public DashboardSummaryDto getDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        List<AssignmentDto> allAssignments = assignmentService.listForUser(principal.id());
        List<AnalysisDtos.AnalysisSummaryDto> allReports = analysisService.listForUser(principal.id());
        List<GroupDtos.ProjectGroupDto> groups = groupService.listGroupsForUser(principal.id());
        List<TaskDtos.TaskDto> myTasks = taskService.listMyTasks(principal.id());

        Instant now = Instant.now();
        List<AssignmentDto> upcoming = allAssignments.stream()
                .filter(a -> a.dueDate() != null && a.dueDate().isAfter(now))
                .sorted(Comparator.comparing(AssignmentDto::dueDate))
                .limit(5)
                .toList();

        int analyzedCount = (int) allAssignments.stream()
                .filter(a -> a.status().name().equals("ANALYZED") || a.status().name().equals("SUBMITTED"))
                .count();

        int openTasksCount = (int) myTasks.stream()
                .filter(t -> t.status() != com.submitcheck.tasks.TaskStatus.DONE)
                .count();

        return new DashboardSummaryDto(
                allAssignments.size(),
                analyzedCount,
                allReports.size(),
                groups.size(),
                openTasksCount,
                allAssignments.stream().limit(6).toList(),
                upcoming,
                allReports.stream().limit(6).toList(),
                groups.stream().limit(5).toList(),
                myTasks.stream().limit(6).toList()
        );
    }
}
