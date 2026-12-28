package com.submitcheck.groups;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<GroupDtos.ProjectGroupDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        return groupService.listGroupsForUser(principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDtos.ProjectGroupDto create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GroupDtos.CreateGroupRequest request
    ) {
        return groupService.createGroup(principal.id(), request);
    }

    @GetMapping("/{groupId}")
    public GroupDtos.ProjectGroupDto get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return groupService.getGroup(groupId, principal.id());
    }

    @PatchMapping("/{groupId}")
    public GroupDtos.ProjectGroupDto update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody GroupDtos.UpdateGroupRequest request
    ) {
        return groupService.updateGroup(groupId, principal.id(), request);
    }

    @DeleteMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        groupService.deleteGroup(groupId, principal.id());
    }

    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDtos.GroupMemberDto addMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody GroupDtos.AddMemberRequest request
    ) {
        return groupService.addMember(groupId, principal.id(), request);
    }

    @PatchMapping("/{groupId}/members/{memberId}")
    public GroupDtos.GroupMemberDto updateMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID memberId,
            @Valid @RequestBody GroupDtos.UpdateMemberRequest request
    ) {
        return groupService.updateMember(groupId, memberId, principal.id(), request);
    }

    @DeleteMapping("/{groupId}/members/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @PathVariable UUID memberId
    ) {
        groupService.removeMember(groupId, memberId, principal.id());
    }
}
