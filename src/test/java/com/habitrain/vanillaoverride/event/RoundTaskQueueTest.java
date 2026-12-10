package com.habitrain.vanillaoverride.event;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoundTaskQueueTest {
    @Test
    void concussionRecoveryWaitsTheFullSixtySeconds() {
        RoundTaskQueue<String> tasks = new RoundTaskQueue<>();
        List<String> events = new ArrayList<>();
        tasks.schedule("round", 100 + 60 * 20, () -> events.add("recovered"));
        for (int tick = 100; tick < 1300; tick++) tasks.tick("round", tick);
        assertEquals(List.of(), events);
        tasks.tick("round", 1300);
        tasks.tick("round", 1301);
        assertEquals(List.of("recovered"), events);
    }

    @Test
    void insurgentRevivalWaitsThreeSecondsIndependentlyOfConcussion() {
        RoundTaskQueue<String> tasks = new RoundTaskQueue<>();
        List<String> events = new ArrayList<>();
        tasks.schedule("round", 1300, () -> events.add("concussion"));
        tasks.schedule("round", 160, () -> events.add("insurgent"));
        tasks.tick("round", 159);
        assertEquals(List.of(), events);
        tasks.tick("round", 160);
        assertEquals(List.of("insurgent"), events);
        tasks.tick("round", 1300);
        assertEquals(List.of("insurgent", "concussion"), events);
    }

    @Test
    void endingARoundCancelsItsRecoveryWithoutCancellingAnotherLevel() {
        RoundTaskQueue<String> tasks = new RoundTaskQueue<>();
        List<String> events = new ArrayList<>();
        tasks.schedule("first", 60, () -> events.add("old round"));
        tasks.schedule("second", 60, () -> events.add("other level"));
        tasks.clear("first");
        tasks.schedule("first", 120, () -> events.add("new round"));
        tasks.tick("first", 60);
        tasks.tick("second", 60);
        assertEquals(List.of("other level"), events);
        tasks.tick("first", 120);
        assertEquals(List.of("other level", "new round"), events);
    }

    @Test
    void endingARoundDuringACallbackCancelsOtherDueCallbacks() {
        RoundTaskQueue<String> tasks = new RoundTaskQueue<>();
        List<String> events = new ArrayList<>();
        tasks.schedule("round", 60, () -> {
            events.add("end");
            tasks.clear("round");
        });
        tasks.schedule("round", 60, () -> events.add("stale revival"));
        tasks.tick("round", 60);
        assertEquals(List.of("end"), events);
    }

    @Test
    void callbacksMayScheduleAnotherTaskAndServerStopCancelsAllLevels() {
        RoundTaskQueue<String> tasks = new RoundTaskQueue<>();
        List<String> events = new ArrayList<>();
        tasks.schedule("round", 60, () -> {
            events.add("first");
            tasks.schedule("round", 61, () -> events.add("second"));
        });
        tasks.tick("round", 60);
        tasks.tick("round", 61);
        assertEquals(List.of("first", "second"), events);
        tasks.schedule("round", 120, () -> events.add("stopped"));
        tasks.schedule("other", 120, () -> events.add("stopped"));
        tasks.clear();
        tasks.tick("round", 120);
        tasks.tick("other", 120);
        assertEquals(List.of("first", "second"), events);
    }
}
