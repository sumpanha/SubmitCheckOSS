package com.submitcheck.similarity;

import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Authorized local-corpus & uploaded-document similarity engine.
 * Detects exact passage matches and near-duplicate sentences across sources
 * the application is explicitly authorized to access.
 * Never claims to scan the full internet or proprietary databases.
 */
@Service
public class SimilarityEngine {

    public static final String DISCLAIMER =
            "Similarity is not automatically plagiarism. Properly quoted or cited text, bibliography entries, and standard academic terminology may match. "
            + "SubmitCheck compares only against your uploaded documents and user-authorized local collection—not the entire internet or proprietary academic databases.";

    public record ComparisonSource(String title, String label, String text) {}

    public record SimilarityOutput(
            double overallSimilarityPercent,
            int exactMatchCount,
            int nearDuplicateCount,
            List<SimilarityDtos.SimilarityMatchDto> matches
    ) {}

    public SimilarityOutput compare(String submissionText, List<ComparisonSource> sources) {
        if (submissionText == null || submissionText.isBlank() || sources.isEmpty()) {
            return new SimilarityOutput(0.0, 0, 0, List.of());
        }

        List<String> submissionSentences = splitSentences(submissionText);
        if (submissionSentences.isEmpty()) {
            return new SimilarityOutput(0.0, 0, 0, List.of());
        }

        int totalSubmissionWords = submissionSentences.stream().mapToInt(s -> tokenize(s).size()).sum();
        if (totalSubmissionWords == 0) {
            return new SimilarityOutput(0.0, 0, 0, List.of());
        }

        List<SimilarityDtos.SimilarityMatchDto> matches = new ArrayList<>();
        Set<Integer> matchedSentenceIndices = new HashSet<>();
        int exactCount = 0;
        int nearCount = 0;

        for (ComparisonSource src : sources) {
            List<String> srcSentences = splitSentences(src.text());
            for (int i = 0; i < submissionSentences.size(); i++) {
                String subSentence = submissionSentences.get(i);
                List<String> subTokens = tokenize(subSentence);
                if (subTokens.size() < 6) continue;

                String subNorm = String.join(" ", subTokens);
                Set<String> subShingles = buildShingles(subTokens, 3);

                double bestScore = 0.0;
                String bestSrcSentence = null;
                boolean bestIsExact = false;

                for (String srcSentence : srcSentences) {
                    List<String> srcTokens = tokenize(srcSentence);
                    if (srcTokens.size() < 6) continue;
                    String srcNorm = String.join(" ", srcTokens);

                    if (subNorm.equals(srcNorm) || (subNorm.length() >= 35 && srcNorm.contains(subNorm))) {
                        bestScore = 100.0;
                        bestSrcSentence = srcSentence;
                        bestIsExact = true;
                        break;
                    }

                    Set<String> srcShingles = buildShingles(srcTokens, 3);
                    double jaccard = jaccardPercent(subShingles, srcShingles);
                    double wordOverlap = wordOverlapPercent(new HashSet<>(subTokens), new HashSet<>(srcTokens));
                    double blended = Math.max(jaccard, wordOverlap * 0.85);
                    if (blended >= 55.0 && blended > bestScore) {
                        bestScore = blended;
                        bestSrcSentence = srcSentence;
                    }
                }

                if (bestSrcSentence != null) {
                    matchedSentenceIndices.add(i);
                    if (bestIsExact) exactCount++;
                    else nearCount++;

                    matches.add(new SimilarityDtos.SimilarityMatchDto(
                            bestIsExact ? "EXACT" : "NEAR_DUPLICATE",
                            src.title(),
                            src.label(),
                            Math.round(bestScore * 10.0) / 10.0,
                            truncate(subSentence, 260),
                            truncate(bestSrcSentence, 260)
                    ));
                }
            }
        }

        int matchedWords = 0;
        for (int idx : matchedSentenceIndices) {
            matchedWords += tokenize(submissionSentences.get(idx)).size();
        }

        double overallPercent = Math.min(100.0, Math.round(((double) matchedWords / totalSubmissionWords) * 1000.0) / 10.0);
        return new SimilarityOutput(overallPercent, exactCount, nearCount, matches);
    }

    private List<String> splitSentences(String text) {
        if (text == null || text.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            for (String s : line.split("(?<=[.!?])\\s+")) {
                String clean = s.trim();
                if (clean.length() >= 25) out.add(clean);
            }
        }
        return out;
    }

    private List<String> tokenize(String sentence) {
        List<String> tokens = new ArrayList<>();
        for (String t : sentence.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (t.length() >= 2) tokens.add(t);
        }
        return tokens;
    }

    private Set<String> buildShingles(List<String> tokens, int k) {
        Set<String> set = new HashSet<>();
        if (tokens.size() < k) {
            set.add(String.join(" ", tokens));
            return set;
        }
        for (int i = 0; i <= tokens.size() - k; i++) {
            set.add(String.join(" ", tokens.subList(i, i + k)));
        }
        return set;
    }

    private double jaccardPercent(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int intersection = 0;
        for (String s : a) {
            if (b.contains(s)) intersection++;
        }
        int union = a.size() + b.size() - intersection;
        return union == 0 ? 0.0 : ((double) intersection / union) * 100.0;
    }

    private double wordOverlapPercent(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        int shared = 0;
        for (String s : a) {
            if (b.contains(s)) shared++;
        }
        return ((double) shared / Math.min(a.size(), b.size())) * 100.0;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
