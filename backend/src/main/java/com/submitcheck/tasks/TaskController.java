package com.submitcheck.tasks;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/tasks/my")
    public List<TaskDtos.TaskDto> myTasks(@AuthenticationPrincipal UserPrincipal principal) {
        return taskService.listMyTasks(principal.id());
    }

    @GetMapping("/groups/{groupId}/tasks")
    public List<TaskDtos.TaskDto> listTasks(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return taskService.listTasks(groupId, principal.id());
    }

    @PostMapping("/groups/{groupId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDtos.TaskDto createTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody TaskDtos.CreateTaskRequest request
    ) {
        return taskService.createTask(groupId, principal.id(), request);
    }

    @PatchMapping("/groups/{groupId}/tasks/{taskId}")
    public TaskDtos.TaskDto updateTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskDtos.UpdateTaskRequest request
    ) {
        return taskService.updateTask(groupId, taskId, principal.id(), request);
    }

    @DeleteMapping("/groups/{groupId}/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID taskId
    ) {
        taskService.deleteTask(groupId, taskId, principal.id());
    }

    @PostMapping("/groups/{groupId}/tasks/propose-distribution")
    public List<TaskDtos.TaskDto> proposeDistribution(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return taskService.proposeDistribution(groupId, principal.id());
    }

    @PostMapping("/groups/{groupId}/tasks/{taskId}/approve")
    public TaskDtos.TaskDto approveTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID taskId
    ) {
        return taskService.approveTask(groupId, taskId, principal.id());
    }

    @GetMapping("/groups/{groupId}/tasks/{taskId}/comments")
    public List<TaskDtos.TaskCommentDto> listComments(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID taskId
    ) {
        return taskService.listComments(groupId, taskId, principal.id());
    }

    @PostMapping("/groups/{groupId}/tasks/{taskId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDtos.TaskCommentDto addComment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskDtos.AddCommentRequest request
    ) {
        return taskService.addComment(groupId, taskId, principal.id(), request);
    }

    @GetMapping("/groups/{groupId}/activity")
    public List<TaskDtos.ActivityLogDto> listActivity(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return taskService.listActivity(groupId, principal.id());
    }

    @GetMapping("/groups/{groupId}/share-plan")
    public ResponseEntity<byte[]> exportSharePlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @RequestParam(required = false) UUID memberId
    ) {
        String md = taskService.renderSharePlanMarkdown(groupId, principal.id(), memberId);
        String filename = memberId != null ? "individual-responsibility-plan.md" : "group-responsibility-plan.md";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "markdown", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(md.getBytes(StandardCharsets.UTF_8));
    }
}
