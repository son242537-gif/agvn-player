package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.GPUInformation;

import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** vulkan.c keeps the library and the instance it asks in variables that all four questions share. */
public class AgvnDriverAskTest {
    @Test
    public void oneThreadAtATimeAsksTheDriver() {
        int asks = 0;
        for (Method m : GPUInformation.class.getDeclaredMethods()) {
            if (!Modifier.isNative(m.getModifiers())) continue;
            asks++;
            assertTrue(m.getName(), Modifier.isSynchronized(m.getModifiers()));
        }
        assertEquals(4, asks);
    }
}
