package dev.blindspot;

import dev.blindspot.config.BlindspotConfig;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldMatcherTest {

    @Test
    void matchesExactWildcardRegexAndExclusions() {
        List<BlindspotConfig.WorldRule> includes = Arrays.asList(
                BlindspotConfig.WorldRule.compile("world"),
                BlindspotConfig.WorldRule.compile("survival_*"),
                BlindspotConfig.WorldRule.compile("regex:^smp_[0-9]+$")
        );
        List<BlindspotConfig.WorldRule> excludes = Collections.singletonList(
                BlindspotConfig.WorldRule.compile("survival_lobby")
        );

        assertTrue(BlindspotConfig.matchesWorldRules("world", includes, excludes));
        assertTrue(BlindspotConfig.matchesWorldRules("survival_main", includes, excludes));
        assertTrue(BlindspotConfig.matchesWorldRules("smp_1", includes, excludes));
        assertFalse(BlindspotConfig.matchesWorldRules("survival_lobby", includes, excludes));
        assertFalse(BlindspotConfig.matchesWorldRules("creative", includes, excludes));
        assertFalse(BlindspotConfig.matchesWorldRules("smp_alpha", includes, excludes));
    }
}
