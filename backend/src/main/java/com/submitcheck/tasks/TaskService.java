package com.submitcheck.tasks;

import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.groups.GroupMember;
import com.submitcheck.groups.GroupService;
import com.submitcheck.groups.ProjectGroup;
import com.submitcheck.groups.ProjectGroupRepository;
import com.submitcheck.requirements.RequirementItem;
import com.submitcheck.requirements.RequirementItemRepository;
import com.submitcheck.users.User;
import com.submitcheck.users.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class TaskService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final GroupService groupService;
    private final ProjectGroupRepository groupRepository;
    private final GroupTaskRepository taskRepository;
    private final TaskCommentRepository commentRepository;
    private final TaskActivityLogRepository activityRepository;
    private final RequirementItemRepository requirementRepository;
    private final TaskDistributionEngine distributionEngine;
    private final UserService userService;

    public TaskService(
            GroupService groupService,
            ProjectGroupRepository groupRepository,
            GroupTaskRepository taskRepository,
            TaskCommentRepository commentRepository,
            TaskActivityLogRepository activityRepository,
            RequirementItemRepository requirementRepository,
            TaskDistributionEngine distributionEngine,
            UserService userService
    ) {
        this.groupService = groupService;
        this.groupRepository = groupRepository;
        this.taskRepository = taskRepository;
        this.commentRepository = commentRepository;
        this.activityRepository = activityRepository;
        this.requirementRepository = requirementRepository;
        this.distributionEngine = distributionEngine;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.TaskDto> listTasks(UUID groupId, UUID userId) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        Map<UUID, String> memberNames = memberNameMap(groupId);
        return taskRepository.findByGroupIdOrderByDisplayOrderAscCreatedAtAsc(groupId)
                .stream()
                .map(t -> toDto(t, group.getName(), memberNames))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.TaskDto> listMyTasks(UUID userId) {
        List<UUID> memberIds = groupService.getMemberIdsForUser(userId);
        if (memberIds.isEmpty()) return List.of();

        List<GroupTask> tasks = taskRepository.findByAssigneeMemberIdInOrderByDueDateAscCreatedAtDesc(memberIds);
        Map<UUID, String> groupNames = new HashMap<>();
        Set<UUID> groupIds = new HashSet<>();
        tasks.forEach(t -> groupIds.add(t.getGroupId()));
        groupRepository.findAllById(groupIds).forEach(g -> groupNames.put(g.getId(), g.getName()));

        User me = userService.getById(userId);
        return tasks.stream()
                .map(t -> new TaskDtos.TaskDto(
                        t.getId(),
                        t.getGroupId(),
                        groupNames.getOrDefault(t.getGroupId(), "Group"),
                        t.getTitle(),
                        t.getDescription(),
                        t.getStatus(),
                        t.getPriority(),
                        t.getEstimatedHours(),
                        t.getAssigneeMemberId(),
                        me.getFullName(),
                        t.getDueDate(),
                        t.getSourceRequirementId(),
                        t.isApproved(),
                        t.getDisplayOrder(),
                        t.getCreatedAt(),
                        t.getUpdatedAt()
                ))
                .toList();
    }

    @Transactional
    public TaskDtos.TaskDto createTask(UUID groupId, UUID userId, TaskDtos.CreateTaskRequest req) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        User actor = userService.getById(userId);
        Map<UUID, String> memberNames = memberNameMap(groupId);

        if (req.assigneeMemberId() != null && !memberNames.containsKey(req.assigneeMemberId())) {
            throw new BadRequestException("INVALID_ASSIGNEE", "Selected assignee does not belong to this group.");
        }

        int order = (int) taskRepository.countByGroupId(groupId);
        GroupTask task = new GroupTask(
                UUID.randomUUID(),
                groupId,
                req.title().trim(),
                req.description() != null && !req.description().isBlank() ? req.description().trim() : null,
                req.priority() != null ? req.priority() : TaskPriority.MEDIUM,
                req.estimatedHours() != null ? req.estimatedHours() : 2.0,
                req.assigneeMemberId(),
                req.dueDate(),
                null,
                true,
                order,
                userId
        );
        taskRepository.save(task);
        logActivity(groupId, task.getId(), actor.getFullName(), "Created task \"" + task.getTitle() + "\"");
        return toDto(task, group.getName(), memberNames);
    }

    @Transactional
    public TaskDtos.TaskDto updateTask(UUID groupId, UUID taskId, UUID userId, TaskDtos.UpdateTaskRequest req) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        User actor = userService.getById(userId);
        Map<UUID, String> memberNames = memberNameMap(groupId);

        GroupTask task = taskRepository.findById(taskId)
                .filter(t -> t.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found."));

        List<String> changes = new ArrayList<>();
        if (req.title() != null && !req.title().isBlank()) task.setTitle(req.title().trim());
        if (req.description() != null) task.setDescription(req.description().isBlank() ? null : req.description().trim());
        if (req.status() != null && req.status() != task.getStatus()) {
            changes.add("moved to " + req.status());
            task.setStatus(req.status());
        }
        if (req.priority() != null) task.setPriority(req.priority());
        if (req.estimatedHours() != null) task.setEstimatedHours(req.estimatedHours());
        if (Boolean.TRUE.equals(req.clearAssignee())) {
            task.setAssigneeMemberId(null);
            changes.add("unassigned");
        } else if (req.assigneeMemberId() != null) {
            if (!memberNames.containsKey(req.assigneeMemberId())) {
                throw new BadRequestException("INVALID_ASSIGNEE", "Selected assignee does not belong to this group.");
            }
            task.setAssigneeMemberId(req.assigneeMemberId());
            changes.add("assigned to " + memberNames.get(req.assigneeMemberId()));
        }
        if (req.dueDate() != null) task.setDueDate(req.dueDate());
        if (req.approved() != null) {
            task.setApproved(req.approved());
            if (req.approved()) changes.add("approved assignment");
        }

        taskRepository.save(task);
        String summary = changes.isEmpty()
                ? "Updated task \"" + task.getTitle() + "\""
                : "Task \"" + task.getTitle() + "\": " + String.join(", ", changes);
        logActivity(groupId, task.getId(), actor.getFullName(), summary);

        return toDto(task, group.getName(), memberNames);
    }

    @Transactional
    public void deleteTask(UUID groupId, UUID taskId, UUID userId) {
        groupService.requireAccessibleGroup(groupId, userId);
        User actor = userService.getById(userId);
        GroupTask task = taskRepository.findById(taskId)
                .filter(t -> t.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found."));
        String title = task.getTitle();
        taskRepository.delete(task);
        logActivity(groupId, null, actor.getFullName(), "Deleted task \"" + title + "\"");
    }

    @Transactional
    public List<TaskDtos.TaskDto> proposeDistribution(UUID groupId, UUID userId) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        User actor = userService.getById(userId);
        List<GroupMember> members = groupService.getMembers(groupId);
        if (members.isEmpty()) {
            throw new BadRequestException("NO_GROUP_MEMBERS", "Add at least one group member before proposing tasks.");
        }

        List<RequirementItem> requirements = group.getAssignmentId() != null
                ? requirementRepository.findByAssignmentIdOrderByDisplayOrderAscCreatedAtAsc(group.getAssignmentId())
                : List.of();

        List<GroupTask> proposed = distributionEngine.proposeTasks(
                groupId, userId, members, requirements, group.getDueDate()
        );
        taskRepository.saveAll(proposed);
        logActivity(groupId, null, actor.getFullName(),
                "Generated " + proposed.size() + " proposed task assignments for team review");

        return listTasks(groupId, userId);
    }

    @Transactional
    public TaskDtos.TaskDto approveTask(UUID groupId, UUID taskId, UUID userId) {
        return updateTask(groupId, taskId, userId,
                new TaskDtos.UpdateTaskRequest(null, null, null, null, null, null, false, null, true));
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.TaskCommentDto> listComments(UUID groupId, UUID taskId, UUID userId) {
        groupService.requireAccessibleGroup(groupId, userId);
        taskRepository.findById(taskId)
                .filter(t -> t.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found."));
        return commentRepository.findByTaskIdOrderByCreatedAtAsc(taskId)
                .stream()
                .map(TaskDtos.TaskCommentDto::from)
                .toList();
    }

    @Transactional
    public TaskDtos.TaskCommentDto addComment(UUID groupId, UUID taskId, UUID userId, TaskDtos.AddCommentRequest req) {
        groupService.requireAccessibleGroup(groupId, userId);
        User actor = userService.getById(userId);
        GroupTask task = taskRepository.findById(taskId)
                .filter(t -> t.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found."));

        TaskComment comment = new TaskComment(UUID.randomUUID(), taskId, userId, actor.getFullName(), req.body().trim());
        commentRepository.save(comment);
        logActivity(groupId, taskId, actor.getFullName(), "Commented on \"" + task.getTitle() + "\"");
        return TaskDtos.TaskCommentDto.from(comment);
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.ActivityLogDto> listActivity(UUID groupId, UUID userId) {
        groupService.requireAccessibleGroup(groupId, userId);
        return activityRepository.findTop30ByGroupIdOrderByCreatedAtDesc(groupId)
                .stream()
                .map(TaskDtos.ActivityLogDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public String renderSharePlanMarkdown(UUID groupId, UUID userId, UUID filterMemberId) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        List<GroupMember> members = groupService.getMembers(groupId);
        List<TaskDtos.TaskDto> allTasks = listTasks(groupId, userId);

        StringBuilder md = new StringBuilder();
        md.append("# SubmitCheck Group Responsibility Plan\n\n");
        md.append("- **Project:** ").append(group.getName()).append("\n");
        if (group.getCourseCode() != null) md.append("- **Course:** ").append(group.getCourseCode()).append("\n");
        if (group.getDueDate() != null) md.append("- **Target Deadline:** ").append(DATE_FMT.format(group.getDueDate())).append("\n");
        md.append("\n");

        List<GroupMember> targetMembers = filterMemberId != null
                ? members.stream().filter(m -> m.getId().equals(filterMemberId)).toList()
                : members;

        for (GroupMember m : targetMembers) {
            List<TaskDtos.TaskDto> memberTasks = allTasks.stream()
                    .filter(t -> m.getId().equals(t.assigneeMemberId()))
                    .toList();
            double totalHours = memberTasks.stream().mapToDouble(TaskDtos.TaskDto::estimatedHours).sum();

            md.append("## ").append(m.getMemberName()).append(" (").append(m.getRole()).append(")\n");
            md.append("- **Email:** ").append(m.getMemberEmail()).append("\n");
            if (m.getPreferredFocus() != null) md.append("- **Focus:** ").append(m.getPreferredFocus()).append("\n");
            md.append("- **Estimated Effort:** ").append(String.format(Locale.ROOT, "%.1f", totalHours))
                    .append(" hrs (Availability: ").append(m.getAvailabilityHours()).append(" hrs/wk)\n\n");

            if (memberTasks.isEmpty()) {
                md.append("_No tasks assigned yet._\n\n");
            } else {
                for (TaskDtos.TaskDto t : memberTasks) {
                    md.append("- [").append(t.status() == TaskStatus.DONE ? "x" : " ").append("] **")
                            .append(t.title()).append("** (`").append(t.status()).append("`, ")
                            .append(t.priority()).append(" priority, ~").append(t.estimatedHours()).append("h")
                            .append(t.dueDate() != null ? ", due " + DATE_FMT.format(t.dueDate()) : "")
                            .append(t.approved() ? "" : ", pending team approval").append(")\n");
                    if (t.description() != null && !t.description().isBlank()) {
                        md.append("  - ").append(t.description()).append("\n");
                    }
                }
                md.append("\n");
            }
        }

        if (filterMemberId == null) {
            List<TaskDtos.TaskDto> unassigned = allTasks.stream().filter(t -> t.assigneeMemberId() == null).toList();
            if (!unassigned.isEmpty()) {
                md.append("## Unassigned Tasks\n\n");
                for (TaskDtos.TaskDto t : unassigned) {
                    md.append("- [ ] **").append(t.title()).append("** (`").append(t.status()).append("`)\n");
                }
            }
        }

        return md.toString();
    }

    private Map<UUID, String> memberNameMap(UUID groupId) {
        Map<UUID, String> map = new HashMap<>();
        for (GroupMember m : groupService.getMembers(groupId)) {
            map.put(m.getId(), m.getMemberName());
        }
        return map;
    }

    private TaskDtos.TaskDto toDto(GroupTask t, String groupName, Map<UUID, String> memberNames) {
        return new TaskDtos.TaskDto(
                t.getId(),
                t.getGroupId(),
                groupName,
                t.getTitle(),
                t.getDescription(),
                t.getStatus(),
                t.getPriority(),
                t.getEstimatedHours(),
                t.getAssigneeMemberId(),
                t.getAssigneeMemberId() != null ? memberNames.get(t.getAssigneeMemberId()) : null,
                t.getDueDate(),
                t.getSourceRequirementId(),
                t.isApproved(),
                t.getDisplayOrder(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    private void logActivity(UUID groupId, UUID taskId, String actorName, String summary) {
        activityRepository.save(new TaskActivityLog(UUID.randomUUID(), groupId, taskId, actorName, summary));
    }
}
