package com.submitcheck.aisignals;

import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.auth.UserPrincipal;
import com.submitcheck.config.SubmitCheckProperties;
import com.submitcheck.users.User;
import com.submitcheck.users.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Optional, experimental AI-writing signals endpoint.
 * Strictly opt-in and never fabricates artificial scores or accuracy percentages.
 * Displays "UNAVAILABLE" whenever no validated detection model is configured.
 */
@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/ai-signals")
public class AiSignalsController {

    private final AssignmentService assignmentService;
    private final UserService userService;
    private final SubmitCheckProperties properties;

    public AiSignalsController(
            AssignmentService assignmentService,
            UserService userService,
            SubmitCheckProperties properties
    ) {
        this.assignmentService = assignmentService;
        this.userService = userService;
        this.properties = properties;
    }

    public record AiSignalsResponse(
            String status, // DISABLED or UNAVAILABLE
            boolean experimental,
            boolean optedIn,
            boolean modelConfigured,
            String message,
            List<String> importantLimitations
    ) {}

    @PostMapping
    public AiSignalsResponse checkSignals(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        assignmentService.requireOwnedAssignment(assignmentId, principal.id());
        User user = userService.getById(principal.id());

        List<String> limitations = List.of(
                "Statistical AI-writing classifiers have significant false-positive rates—especially for non-native English writers, structured technical prose, and edited drafts.",
                "Statistical text patterns can never prove AI authorship or academic misconduct.",
                "SubmitCheck never fabricates accuracy percentages or synthetic detection scores.",
                "You can disable this experimental feature at any time in Profile & Settings."
        );

        if (!user.isAiDetectionEnabled()) {
            return new AiSignalsResponse(
                    "DISABLED",
                    true,
                    false,
                    false,
                    "Experimental AI-writing signal analysis is currently disabled on your account. Enable it in Profile & Settings if you wish to opt in.",
                    limitations
            );
        }

        boolean configured = properties.ai() != null && properties.ai().detectionModelConfigured();
        if (!configured) {
            return new AiSignalsResponse(
                    "UNAVAILABLE",
                    true,
                    true,
                    false,
                    "Unavailable — No validated AI-writing detection model is configured on this SubmitCheck instance. SubmitCheck refuses to generate artificial detection scores.",
                    limitations
            );
        }

        return new AiSignalsResponse(
                "UNAVAILABLE",
                true,
                true,
                true,
                "Unavailable — External validated detection adapter is not attached in this build.",
                limitations
        );
    }
}
