package com.submitcheck.groups;

import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ConflictException;
import com.submitcheck.common.exceptions.ForbiddenException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.users.User;
import com.submitcheck.users.UserRepository;
import com.submitcheck.users.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class GroupService {

    private final ProjectGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final AssignmentService assignmentService;

    public GroupService(
            ProjectGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            UserService userService,
            UserRepository userRepository,
            AssignmentService assignmentService
    ) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.userService = userService;
        this.userRepository = userRepository;
        this.assignmentService = assignmentService;
    }

    @Transactional
    public GroupDtos.ProjectGroupDto createGroup(UUID userId, GroupDtos.CreateGroupRequest req) {
        User creator = userService.getById(userId);
        if (req.assignmentId() != null) {
            assignmentService.requireOwnedAssignment(req.assignmentId(), userId);
        }

        UUID groupId = UUID.randomUUID();
        ProjectGroup group = new ProjectGroup(
                groupId,
                req.name().trim(),
                req.courseCode() != null && !req.courseCode().isBlank() ? req.courseCode().trim() : null,
                req.description() != null && !req.description().isBlank() ? req.description().trim() : null,
                req.assignmentId(),
                req.dueDate(),
                userId
        );
        groupRepository.save(group);

        GroupMember ownerMember = new GroupMember(
                UUID.randomUUID(),
                groupId,
                creator.getId(),
                creator.getFullName(),
                creator.getEmail().toLowerCase(Locale.ROOT),
                GroupRole.OWNER,
                "Project Coordination",
                8
        );
        memberRepository.save(ownerMember);

        return GroupDtos.ProjectGroupDto.from(group, List.of(ownerMember));
    }

    @Transactional(readOnly = true)
    public List<GroupDtos.ProjectGroupDto> listGroupsForUser(UUID userId) {
        User user = userService.getById(userId);
        LinkedHashSet<UUID> groupIds = new LinkedHashSet<>();

        groupRepository.findByCreatedByOrderByUpdatedAtDesc(userId).forEach(g -> groupIds.add(g.getId()));
        memberRepository.findByUserId(userId).forEach(m -> groupIds.add(m.getGroupId()));
        memberRepository.findByMemberEmailIgnoreCase(user.getEmail()).forEach(m -> groupIds.add(m.getGroupId()));

        if (groupIds.isEmpty()) return List.of();

        Map<UUID, ProjectGroup> groupMap = new HashMap<>();
        groupRepository.findAllById(groupIds).forEach(g -> groupMap.put(g.getId(), g));

        return groupIds.stream()
                .map(groupMap::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(ProjectGroup::getUpdatedAt).reversed())
                .map(g -> GroupDtos.ProjectGroupDto.from(g, memberRepository.findByGroupIdOrderByJoinedAtAsc(g.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectGroup requireAccessibleGroup(UUID groupId, UUID userId) {
        ProjectGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group workspace not found."));
        if (group.getCreatedBy().equals(userId) || memberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            return group;
        }
        User user = userService.getById(userId);
        if (memberRepository.existsByGroupIdAndMemberEmailIgnoreCase(groupId, user.getEmail())) {
            return group;
        }
        throw new ForbiddenException("You do not have permission to access this group workspace.");
    }

    @Transactional(readOnly = true)
    public GroupDtos.ProjectGroupDto getGroup(UUID groupId, UUID userId) {
        ProjectGroup group = requireAccessibleGroup(groupId, userId);
        List<GroupMember> members = memberRepository.findByGroupIdOrderByJoinedAtAsc(groupId);
        return GroupDtos.ProjectGroupDto.from(group, members);
    }

    @Transactional
    public GroupDtos.ProjectGroupDto updateGroup(UUID groupId, UUID userId, GroupDtos.UpdateGroupRequest req) {
        ProjectGroup group = requireAccessibleGroup(groupId, userId);
        if (req.name() != null && !req.name().isBlank()) group.setName(req.name().trim());
        if (req.courseCode() != null) group.setCourseCode(req.courseCode().isBlank() ? null : req.courseCode().trim());
        if (req.description() != null) group.setDescription(req.description().isBlank() ? null : req.description().trim());
        if (req.assignmentId() != null) {
            assignmentService.requireOwnedAssignment(req.assignmentId(), userId);
            group.setAssignmentId(req.assignmentId());
        }
        if (req.dueDate() != null) group.setDueDate(req.dueDate());
        groupRepository.save(group);
        return GroupDtos.ProjectGroupDto.from(group, memberRepository.findByGroupIdOrderByJoinedAtAsc(groupId));
    }

    @Transactional
    public void deleteGroup(UUID groupId, UUID userId) {
        ProjectGroup group = requireAccessibleGroup(groupId, userId);
        if (!group.getCreatedBy().equals(userId)) {
            throw new ForbiddenException("Only the group creator can delete this workspace.");
        }
        groupRepository.delete(group);
    }

    @Transactional
    public GroupDtos.GroupMemberDto addMember(UUID groupId, UUID userId, GroupDtos.AddMemberRequest req) {
        ProjectGroup group = requireAccessibleGroup(groupId, userId);
        String email = req.memberEmail().trim().toLowerCase(Locale.ROOT);
        if (memberRepository.existsByGroupIdAndMemberEmailIgnoreCase(groupId, email)) {
            throw new ConflictException("A member with that email is already in this group.");
        }

        UUID linkedUserId = userRepository.findByEmailIgnoreCase(email).map(User::getId).orElse(null);
        GroupMember member = new GroupMember(
                UUID.randomUUID(),
                groupId,
                linkedUserId,
                req.memberName().trim(),
                email,
                req.role() != null ? req.role() : GroupRole.MEMBER,
                req.preferredFocus() != null && !req.preferredFocus().isBlank() ? req.preferredFocus().trim() : null,
                req.availabilityHours() != null ? req.availabilityHours() : 6
        );
        memberRepository.save(member);
        group.touch();
        groupRepository.save(group);
        return GroupDtos.GroupMemberDto.from(member);
    }

    @Transactional
    public GroupDtos.GroupMemberDto updateMember(
            UUID groupId,
            UUID memberId,
            UUID userId,
            GroupDtos.UpdateMemberRequest req
    ) {
        requireAccessibleGroup(groupId, userId);
        GroupMember member = memberRepository.findById(memberId)
                .filter(m -> m.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Group member not found."));
        if (req.memberName() != null && !req.memberName().isBlank()) member.setMemberName(req.memberName().trim());
        if (req.role() != null) member.setRole(req.role());
        if (req.preferredFocus() != null) member.setPreferredFocus(req.preferredFocus().isBlank() ? null : req.preferredFocus().trim());
        if (req.availabilityHours() != null) member.setAvailabilityHours(req.availabilityHours());
        return GroupDtos.GroupMemberDto.from(memberRepository.save(member));
    }

    @Transactional
    public void removeMember(UUID groupId, UUID memberId, UUID userId) {
        ProjectGroup group = requireAccessibleGroup(groupId, userId);
        GroupMember member = memberRepository.findById(memberId)
                .filter(m -> m.getGroupId().equals(groupId))
                .orElseThrow(() -> new ResourceNotFoundException("Group member not found."));
        if (member.getRole() == GroupRole.OWNER && group.getCreatedBy().equals(member.getUserId())) {
            throw new BadRequestException("CANNOT_REMOVE_OWNER", "The workspace owner cannot be removed.");
        }
        memberRepository.delete(member);
    }

    @Transactional(readOnly = true)
    public List<GroupMember> getMembers(UUID groupId) {
        return memberRepository.findByGroupIdOrderByJoinedAtAsc(groupId);
    }

    @Transactional(readOnly = true)
    public List<UUID> getMemberIdsForUser(UUID userId) {
        User user = userService.getById(userId);
        Set<UUID> ids = new LinkedHashSet<>();
        memberRepository.findByUserId(userId).forEach(m -> ids.add(m.getId()));
        memberRepository.findByMemberEmailIgnoreCase(user.getEmail()).forEach(m -> ids.add(m.getId()));
        return new ArrayList<>(ids);
    }
}
