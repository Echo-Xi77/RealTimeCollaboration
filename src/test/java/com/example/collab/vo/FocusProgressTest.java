package com.example.collab.vo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FocusProgressTest {
    @Test
    void keepsPartialMinutesAndCarriesSurplusAcrossLevels() {
        assertEquals(new FocusProgress(0, 1, 0, 25, 0), FocusProgress.fromSeconds(0));
        assertEquals(new FocusProgress(24, 1, 24, 25, 59), FocusProgress.fromSeconds(1499));
        assertEquals(new FocusProgress(25, 2, 0, 30, 0), FocusProgress.fromSeconds(1500));
        assertEquals(new FocusProgress(58, 3, 3, 35, 4), FocusProgress.fromSeconds(58 * 60 + 4));
    }
}

