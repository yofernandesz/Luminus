package com.example.luminus;

import org.junit.Test;

import static org.junit.Assert.*;

public class LightSessionTest {
    @Test
    public void classifiesAtEachThreshold() {
        assertEquals(LightSession.Level.DARK, LightSession.classify(0));
        assertEquals(LightSession.Level.DARK, LightSession.classify(99.99f));
        assertEquals(LightSession.Level.LOW, LightSession.classify(100));
        assertEquals(LightSession.Level.LOW, LightSession.classify(299.99f));
        assertEquals(LightSession.Level.MODERATE, LightSession.classify(300));
        assertEquals(LightSession.Level.MODERATE, LightSession.classify(749.99f));
        assertEquals(LightSession.Level.INTENSE, LightSession.classify(750));
        assertEquals(LightSession.Level.INTENSE, LightSession.classify(50_000));
    }

    @Test
    public void rejectsInvalidValuesAndAcceptsZero() {
        LightSession session = new LightSession();
        session.record(1000, Float.NaN);
        session.record(2000, Float.POSITIVE_INFINITY);
        session.record(3000, Float.NEGATIVE_INFINITY);
        session.record(4000, -1);
        assertTrue(session.history.isEmpty());
        assertTrue(Float.isNaN(session.min()));
        assertTrue(Float.isNaN(session.max()));
        assertTrue(Double.isNaN(session.average()));

        session.record(5000, 0);
        assertEquals(1, session.history.size());
        assertEquals(0, session.average(), 0);
    }

    @Test
    public void expiresChartPointsWithoutDiscardingSessionStatistics() {
        LightSession session = new LightSession();
        session.record(1000, 20);
        session.record(2000, 80);
        session.record(3000, 200);
        session.prune(61000);
        assertEquals(3, session.history.size());
        session.prune(61001);
        assertEquals(2, session.history.size());
        assertEquals(80, session.history.getFirst().lux, 0);
        assertEquals(20, session.min(), 0);
        assertEquals(200, session.max(), 0);
        assertEquals(100, session.average(), 0);
    }
}
