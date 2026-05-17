package com.everest.locker.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SizeTest {

    @Test
    void smallFitsOnlyInAllSizes() {
        assertThat(Size.SMALL.canFit(Size.SMALL)).isTrue();
        assertThat(Size.MEDIUM.canFit(Size.SMALL)).isTrue();
        assertThat(Size.LARGE.canFit(Size.SMALL)).isTrue();
    }

    @Test
    void mediumDoesNotFitInSmall() {
        assertThat(Size.SMALL.canFit(Size.MEDIUM)).isFalse();
        assertThat(Size.MEDIUM.canFit(Size.MEDIUM)).isTrue();
        assertThat(Size.LARGE.canFit(Size.MEDIUM)).isTrue();
    }

    @Test
    void largeOnlyFitsInLarge() {
        assertThat(Size.SMALL.canFit(Size.LARGE)).isFalse();
        assertThat(Size.MEDIUM.canFit(Size.LARGE)).isFalse();
        assertThat(Size.LARGE.canFit(Size.LARGE)).isTrue();
    }
}
