package luis122448.platformtraining.application.domain.progress;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WatchedRangesTest {

    @Test
    void mergesOverlappingAndAdjacentRanges() {
        List<double[]> stored = WatchedRanges.sanitize(List.of(List.of(0.0, 30.0), List.of(60.0, 90.0)), 265);
        List<double[]> incoming = WatchedRanges.sanitize(List.of(List.of(25.0, 45.0), List.of(45.5, 61.0)), 265);
        List<double[]> merged = WatchedRanges.merge(stored, incoming);
        assertEquals(1, merged.size());
        assertEquals(90.0, WatchedRanges.total(merged), 0.001);
    }

    @Test
    void repeatedSaveIsIdempotent() {
        List<double[]> a = WatchedRanges.sanitize(List.of(List.of(0.0, 40.0)), 265);
        List<double[]> once = WatchedRanges.merge(List.of(), a);
        List<double[]> twice = WatchedRanges.merge(once, a);
        assertEquals(WatchedRanges.total(once), WatchedRanges.total(twice), 0.001);
    }

    @Test
    void sanitizeClampsAndDropsInvalid() {
        List<double[]> r = WatchedRanges.sanitize(List.of(
                List.of(-5.0, 10.0), List.of(20.0, 10.0), List.of(250.0, 9999.0), List.of(1.0)), 265);
        assertEquals(2, r.size());
        assertEquals(10.0 + 15.0, WatchedRanges.total(r), 0.001);
    }
}
