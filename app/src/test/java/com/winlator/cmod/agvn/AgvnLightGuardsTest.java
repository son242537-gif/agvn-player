/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import com.winlator.cmod.agvn.AgvnLightGuards.Offer;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** The buttons of a "Chạy nhẹ" game's heat bar. */
public class AgvnLightGuardsTest {
    @Test
    public void thirtyFramesAreOfferedWhereTheGameCanAndIsNotAtThemYet() {
        assertEquals(Collections.singletonList(Offer.LATER), AgvnLightGuards.offers(false, false));
        assertEquals(Arrays.asList(Offer.LATER, Offer.COOL), AgvnLightGuards.offers(false, true));
        assertEquals(Arrays.asList(Offer.ACK, Offer.COOL), AgvnLightGuards.offers(true, true)); // "Máy bố, bố biết"
    }
}
