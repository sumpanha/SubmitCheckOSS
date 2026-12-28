package com.submitcheck.history;

import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import com.submitcheck.users.User;
import com.submitcheck.users.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class RevisionHistoryService {

    public static final String AUTHORSHIP_DISCLAIMER =
            "Revision history records upload timestamps, document diffs, and contributor notes to help you track progress. "
            + "Recorded activity is NOT cryptographic or legal proof of authorship—SubmitCheck never claims to prove who wrote a document based on revision history alone.";

    private final AssignmentService assignmentService;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final DocumentRevisionNoteRepository noteRepository;
    private final UserService userService;

    public RevisionHistoryService(
            AssignmentService assignmentService,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            DocumentRevisionNoteRepository noteRepository,
            UserService userService
    ) {
        this.assignmentService = assignmentService;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.noteRepository = noteRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public RevisionHistoryDtos.RevisionTimelineDto getTimeline(UUID assignmentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);

        List<Document> submissionsDesc = documentRepository
                .findByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.SUBMISSION);

        // Compute deltas in ascending chronological order, then return newest first
        List<Document> asc = new ArrayList<>(submissionsDesc);
        Collections.reverse(asc);

        Map<UUID, List<RevisionHistoryDtos.RevisionNoteDto>> notesByDoc = new HashMap<>();
        for (DocumentRevisionNote n : noteRepository.findByAssignmentIdOrderByCreatedAtDesc(assignmentId)) {
            notesByDoc.computeIfAbsent(n.getDocumentId(), k -> new ArrayList<>())
                    .add(RevisionHistoryDtos.RevisionNoteDto.from(n));
        }

        List<RevisionHistoryDtos.RevisionVersionDto> versionsAsc = new ArrayList<>();
        Document prev = null;
        for (Document cur : asc) {
            int curWords = cur.getWordCount() != null ? cur.getWordCount() : 0;
            int curPages = cur.getPageCount() != null ? cur.getPageCount() : 0;
            Integer delta = null;
            String summary;
            if (prev == null) {
                summary = "Initial submission upload (" + curWords + " words, " + curPages + " page(s)/slide(s)).";
            } else {
                int prevWords = prev.getWordCount() != null ? prev.getWordCount() : 0;
                delta = curWords - prevWords;
                String sign = delta >= 0 ? "+" : "";
                summary = "Updated from v" + prev.getVersionNumber() + " (" + sign + delta + " words; total " + curWords + " words).";
            }

            versionsAsc.add(new RevisionHistoryDtos.RevisionVersionDto(
                    cur.getId(),
                    cur.getVersionNumber(),
                    cur.getOriginalFilename(),
                    cur.getFileFormat(),
                    curWords,
                    curPages,
                    delta,
                    summary,
                    cur.getCreatedAt(),
                    notesByDoc.getOrDefault(cur.getId(), List.of())
            ));
            prev = cur;
        }

        Collections.reverse(versionsAsc);
        return new RevisionHistoryDtos.RevisionTimelineDto(assignmentId, versionsAsc, AUTHORSHIP_DISCLAIMER);
    }

    @Transactional
    public RevisionHistoryDtos.RevisionNoteDto addNote(
            UUID assignmentId,
            UUID userId,
            RevisionHistoryDtos.AddRevisionNoteRequest req
    ) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        documentRepository.findById(req.documentId())
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Document version not found."));
        User author = userService.getById(userId);
        DocumentRevisionNote note = new DocumentRevisionNote(
                UUID.randomUUID(),
                assignmentId,
                req.documentId(),
                userId,
                author.getFullName(),
                req.noteText().trim()
        );
        return RevisionHistoryDtos.RevisionNoteDto.from(noteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public RevisionHistoryDtos.VersionDiffDto compareVersions(UUID assignmentId, UUID fromDocId, UUID toDocId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);

        Document from = documentRepository.findById(fromDocId)
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Source version document not found."));
        Document to = documentRepository.findById(toDocId)
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Target version document not found."));

        Set<String> fromHeadings = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(from.getId())
                .stream().map(DocumentSection::getHeading).collect(LinkedHashSet::new, Set::add, Set::addAll);
        Set<String> toHeadings = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(to.getId())
                .stream().map(DocumentSection::getHeading).collect(LinkedHashSet::new, Set::add, Set::addAll);

        List<String> addedHeadings = toHeadings.stream().filter(h -> !fromHeadings.contains(h)).toList();
        List<String> removedHeadings = fromHeadings.stream().filter(h -> !toHeadings.contains(h)).toList();

        Set<String> fromLines = extractNormalizedLines(from.getExtractedText());
        Set<String> toLines = extractNormalizedLines(to.getExtractedText());

        List<String> addedLines = toLines.stream().filter(l -> !fromLines.contains(l)).limit(10).toList();
        List<String> removedLines = fromLines.stream().filter(l -> !toLines.contains(l)).limit(10).toList();

        int wordDelta = (to.getWordCount() != null ? to.getWordCount() : 0)
                - (from.getWordCount() != null ? from.getWordCount() : 0);
        int pageDelta = (to.getPageCount() != null ? to.getPageCount() : 0)
                - (from.getPageCount() != null ? from.getPageCount() : 0);

        String summary = String.format(
                "Compared v%d to v%d: %+d words, %+d page(s), %d added heading(s), %d removed heading(s).",
                from.getVersionNumber(), to.getVersionNumber(), wordDelta, pageDelta,
                addedHeadings.size(), removedHeadings.size()
        );

        return new RevisionHistoryDtos.VersionDiffDto(
                from.getId(), from.getVersionNumber(), from.getOriginalFilename(),
                to.getId(), to.getVersionNumber(), to.getOriginalFilename(),
                wordDelta, pageDelta, addedHeadings, removedHeadings,
                addedLines, removedLines, summary
        );
    }

    private Set<String> extractNormalizedLines(String text) {
        Set<String> lines = new LinkedHashSet<>();
        if (text == null) return lines;
        for (String raw : text.split("\\r?\\n")) {
            String trimmed = raw.trim();
            if (trimmed.length() >= 12) lines.add(trimmed);
        }
        return lines;
    }
}
