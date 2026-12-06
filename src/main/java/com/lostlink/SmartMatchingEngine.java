package com.lostlink;

import com.lostlink.model.Item;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * =========================================================================
 * SMART MATCHING ENGINE (25CS2831 Java Programming Lab)
 * =========================================================================
 * Weighted multi-attribute similarity algorithm that correlates LostItem and
 * FoundItem reports using category, tokenized name/keyword similarity, brand,
 * colour, campus location proximity, and chronological date plausibility.
 *
 * Demonstrates Core Java Concepts:
 * - Static constants and helper algorithms
 * - Java Collections: Set, HashSet, List, ArrayList
 * - Text tokenization, stop-word filtering, and Jaccard/overlap scoring
 */
public class SmartMatchingEngine {

    public static final int WEIGHT_CATEGORY = 25;
    public static final int WEIGHT_NAME_KEYWORDS = 30;
    public static final int WEIGHT_BRAND = 15;
    public static final int WEIGHT_COLOUR = 10;
    public static final int WEIGHT_LOCATION = 12;
    public static final int WEIGHT_DATE = 8;
    public static final int MIN_MATCH_THRESHOLD = 45;

    private static final Set<String> STOP_WORDS = Set.of(
        "the", "and", "with", "near", "from", "that", "this", "for", "was", "are",
        "found", "lost", "item", "campus", "floor", "side", "inside", "outside",
        "small", "large", "left", "kept", "desk", "table", "room", "have", "has",
        "black", "white", "blue", "red", "green", "silver", "grey", "gray",
        "brown", "pink", "yellow", "navy", "matte", "dark", "light"
    );

    public record MatchResult(int score, List<String> reasons) {}

    /**
     * Evaluates similarity between a LostItem and a FoundItem on a 0–100 scale.
     */
    public static MatchResult evaluateMatch(Item lost, Item found) {
        if (lost == null || found == null) {
            return new MatchResult(0, Collections.emptyList());
        }

        int totalScore = 0;
        List<String> reasons = new ArrayList<>();

        // 1. Category Match (25 pts)
        int catScore = scoreCategory(lost.getCategory(), found.getCategory());
        if (catScore > 0) {
            totalScore += catScore;
            reasons.add("Category: " + found.getCategory() + " (+" + catScore + "%)");
        }

        // 2. Item Name & Keyword Similarity (30 pts)
        int kwScore = scoreNameAndDescription(lost, found);
        if (kwScore > 0) {
            totalScore += kwScore;
            reasons.add("Item & Keyword Similarity (+" + kwScore + "%)");
        }

        // 3. Brand Match (15 pts)
        int brandScore = scoreBrand(lost, found);
        if (brandScore > 0) {
            totalScore += brandScore;
            String matchedBrand = safeNotBlank(found.getBrand()) ? found.getBrand() : lost.getBrand();
            reasons.add("Brand: " + matchedBrand + " (+" + brandScore + "%)");
        }

        // 4. Colour Match (10 pts)
        int colourScore = scoreColour(lost.getColour(), found.getColour());
        if (colourScore > 0) {
            totalScore += colourScore;
            reasons.add("Colour: " + found.getColour() + " (+" + colourScore + "%)");
        }

        // 5. Campus Location Proximity (12 pts)
        int locScore = scoreLocation(lost.getLocation(), found.getLocation());
        if (locScore > 0) {
            totalScore += locScore;
            reasons.add("Location Proximity (+" + locScore + "%)");
        }

        // 6. Chronological Plausibility (8 pts)
        int dateScore = scoreTimeline(lost.getReportDate(), found.getReportDate());
        if (dateScore > 0) {
            totalScore += dateScore;
            reasons.add("Timeline Match (+" + dateScore + "%)");
        }

        // Guardrail 1: If category and item name both mismatch completely, cap low so false positives don't leak
        if (catScore == 0 && kwScore < 10) {
            totalScore = Math.min(totalScore, 30);
        }
        // Guardrail 2: Require at least some item/keyword or brand match so distinct items in the same category/colour/building don't false-match
        if (kwScore == 0 && brandScore == 0) {
            totalScore = Math.min(totalScore, 35);
        }

        return new MatchResult(Math.min(100, totalScore), reasons);
    }

    private static int scoreCategory(String lostCat, String foundCat) {
        if (!safeNotBlank(lostCat) || !safeNotBlank(foundCat)) return 0;
        if (lostCat.trim().equalsIgnoreCase(foundCat.trim())) {
            return WEIGHT_CATEGORY;
        }
        Set<String> t1 = tokenize(lostCat);
        Set<String> t2 = tokenize(foundCat);
        t1.retainAll(t2);
        return t1.isEmpty() ? 0 : 15;
    }

    private static int scoreNameAndDescription(Item lost, Item found) {
        Set<String> lostNameTokens = tokenize(lost.getItemName());
        Set<String> foundNameTokens = tokenize(found.getItemName());

        int namePoints = 0;
        if (!lostNameTokens.isEmpty() && !foundNameTokens.isEmpty()) {
            Set<String> intersection = new HashSet<>(lostNameTokens);
            intersection.retainAll(foundNameTokens);

            Set<String> union = new HashSet<>(lostNameTokens);
            union.addAll(foundNameTokens);

            double jaccard = (double) intersection.size() / union.size();
            // Boost if direct substring or strong overlap exists
            String ln = lost.getItemName().toLowerCase().trim();
            String fn = found.getItemName().toLowerCase().trim();
            if (ln.equals(fn)) {
                namePoints = 20;
            } else if (ln.contains(fn) || fn.contains(ln)) {
                namePoints = 18;
            } else {
                namePoints = (int) Math.round(jaccard * 20);
            }
        }

        Set<String> lostAll = tokenize((lost.getItemName() != null ? lost.getItemName() : "") + " " +
                                       (lost.getDescription() != null ? lost.getDescription() : ""));
        Set<String> foundAll = tokenize((found.getItemName() != null ? found.getItemName() : "") + " " +
                                        (found.getDescription() != null ? found.getDescription() : ""));
        lostAll.removeAll(lostNameTokens);
        foundAll.removeAll(foundNameTokens);

        int descPoints = 0;
        if (!lostAll.isEmpty() && !foundAll.isEmpty()) {
            Set<String> overlap = new HashSet<>(lostAll);
            overlap.retainAll(foundAll);
            if (overlap.size() >= 3) {
                descPoints = 10;
            } else if (overlap.size() == 2) {
                descPoints = 7;
            } else if (overlap.size() == 1) {
                descPoints = 4;
            }
        }

        // Cross-check if lost name tokens appear in found description or vice versa
        Set<String> lostFull = tokenize((lost.getItemName() != null ? lost.getItemName() : "") + " " +
                                        (lost.getDescription() != null ? lost.getDescription() : ""));
        Set<String> foundFull = tokenize((found.getItemName() != null ? found.getItemName() : "") + " " +
                                         (found.getDescription() != null ? found.getDescription() : ""));
        Set<String> cross = new HashSet<>(lostFull);
        cross.retainAll(foundFull);
        int combined = Math.min(WEIGHT_NAME_KEYWORDS, namePoints + descPoints);
        if (combined < 15 && cross.size() >= 2) {
            combined = Math.min(WEIGHT_NAME_KEYWORDS, Math.max(combined, cross.size() * 6));
        }
        return combined;
    }

    private static int scoreBrand(Item lost, Item found) {
        String b1 = lost.getBrand();
        String b2 = found.getBrand();
        if (safeNotBlank(b1) && safeNotBlank(b2)) {
            String n1 = b1.trim().toLowerCase();
            String n2 = b2.trim().toLowerCase();
            if (n1.equals(n2) || n1.contains(n2) || n2.contains(n1)) {
                return WEIGHT_BRAND;
            }
            return 0;
        }
        // Fallback: check if one's brand appears inside the other's name or description
        if (safeNotBlank(b1)) {
            String text = ((found.getItemName() != null ? found.getItemName() : "") + " " +
                           (found.getDescription() != null ? found.getDescription() : "")).toLowerCase();
            if (text.contains(b1.trim().toLowerCase())) return 10;
        }
        if (safeNotBlank(b2)) {
            String text = ((lost.getItemName() != null ? lost.getItemName() : "") + " " +
                           (lost.getDescription() != null ? lost.getDescription() : "")).toLowerCase();
            if (text.contains(b2.trim().toLowerCase())) return 10;
        }
        return 0;
    }

    private static int scoreColour(String c1, String c2) {
        if (!safeNotBlank(c1) || !safeNotBlank(c2)) return 0;
        if (c1.trim().equalsIgnoreCase(c2.trim())) return WEIGHT_COLOUR;
        Set<String> t1 = new HashSet<>(Arrays.asList(c1.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").trim().split("\\s+")));
        Set<String> t2 = new HashSet<>(Arrays.asList(c2.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").trim().split("\\s+")));
        t1.removeIf(String::isEmpty);
        t2.removeIf(String::isEmpty);
        t1.retainAll(t2);
        return t1.isEmpty() ? 0 : WEIGHT_COLOUR;
    }

    private static int scoreLocation(String l1, String l2) {
        if (!safeNotBlank(l1) || !safeNotBlank(l2)) return 0;
        String s1 = l1.trim().toLowerCase();
        String s2 = l2.trim().toLowerCase();
        if (s1.equals(s2)) return WEIGHT_LOCATION;

        Set<String> t1 = tokenize(s1);
        Set<String> t2 = tokenize(s2);
        if (t1.isEmpty() || t2.isEmpty()) return 0;

        Set<String> overlap = new HashSet<>(t1);
        overlap.retainAll(t2);
        if (overlap.size() >= 2) return WEIGHT_LOCATION;
        if (overlap.size() == 1) return 8;
        return 0;
    }

    private static int scoreTimeline(LocalDate lostDate, LocalDate foundDate) {
        if (lostDate == null || foundDate == null) return 4;
        long daysBetween = ChronoUnit.DAYS.between(lostDate, foundDate);
        // Allow -1 day tolerance for delayed reporting
        if (daysBetween < -1) return 0;
        if (daysBetween <= 2) return WEIGHT_DATE;
        if (daysBetween <= 7) return 5;
        if (daysBetween <= 30) return 2;
        return 0;
    }

    public static Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null || text.isBlank()) return tokens;
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        for (String part : cleaned.split("\\s+")) {
            if (part.length() >= 2 && !STOP_WORDS.contains(part)) {
                // Basic singular normalization (e.g., earbuds -> earbud, calculators -> calculator)
                if (part.length() > 4 && part.endsWith("s") && !part.endsWith("ss")) {
                    tokens.add(part.substring(0, part.length() - 1));
                } else {
                    tokens.add(part);
                }
            }
        }
        return tokens;
    }

    private static boolean safeNotBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
