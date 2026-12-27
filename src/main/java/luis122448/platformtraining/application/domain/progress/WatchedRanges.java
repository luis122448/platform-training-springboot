package luis122448.platformtraining.application.domain.progress;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Played intervals of a video, in seconds. Ranges sent by the player are sanitized (finite, ordered,
 * clamped to the duration), merged with the stored ones and kept sorted and non-overlapping, so a
 * repeated or out-of-order save never counts the same second twice.
 */
public final class WatchedRanges {

    // Gaps shorter than this are treated as continuous playback (player sampling jitter)
    static final double JOIN_GAP_SECONDS = 1.0;
    // Upper bound of stored ranges per class (keeps the row small even with a misbehaving client)
    static final int MAX_RANGES = 200;

    private WatchedRanges() { }

    /** Drops invalid pairs and clamps to [0, duration] (no upper clamp when duration <= 0). */
    public static List<double[]> sanitize(List<List<Double>> raw, double duration) {
        List<double[]> out = new ArrayList<>();
        if (raw == null) {
            return out;
        }
        for (List<Double> pair : raw) {
            if (pair == null || pair.size() < 2 || pair.get(0) == null || pair.get(1) == null) {
                continue;
            }
            double start = pair.get(0);
            double end = pair.get(1);
            if (!Double.isFinite(start) || !Double.isFinite(end)) {
                continue;
            }
            start = Math.max(0, start);
            if (duration > 0) {
                end = Math.min(duration, end);
            }
            if (end > start) {
                out.add(new double[]{start, end});
            }
        }
        return out;
    }

    /** Union of both lists, sorted and merged (gaps under JOIN_GAP_SECONDS are closed). */
    public static List<double[]> merge(List<double[]> a, List<double[]> b) {
        List<double[]> all = new ArrayList<>(a.size() + b.size());
        a.forEach(r -> all.add(r.clone()));
        b.forEach(r -> all.add(r.clone()));
        all.sort(Comparator.comparingDouble(r -> r[0]));
        List<double[]> merged = new ArrayList<>();
        for (double[] range : all) {
            double[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && range[0] <= last[1] + JOIN_GAP_SECONDS) {
                last[1] = Math.max(last[1], range[1]);
            } else {
                merged.add(range);
            }
        }
        // Too fragmented: close the smallest gaps first is overkill here, just fold the tail
        while (merged.size() > MAX_RANGES) {
            double[] tail = merged.remove(merged.size() - 1);
            double[] prev = merged.get(merged.size() - 1);
            prev[1] = Math.max(prev[1], tail[1]);
        }
        return merged;
    }

    public static double total(List<double[]> ranges) {
        return ranges.stream().mapToDouble(r -> r[1] - r[0]).sum();
    }

    public static List<double[]> fromJson(List<List<Double>> stored) {
        return sanitize(stored, 0);
    }

    /** Rounded to 0.1 s for storage. */
    public static List<List<Double>> toJson(List<double[]> ranges) {
        List<List<Double>> out = new ArrayList<>(ranges.size());
        for (double[] r : ranges) {
            out.add(List.of(Math.round(r[0] * 10) / 10.0, Math.round(r[1] * 10) / 10.0));
        }
        return out;
    }
}
