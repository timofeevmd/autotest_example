package io.example.qa.gen;

import org.testng.annotations.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DistributionStrategyTest {

    @Test public void evenBalancesRemainderToFrontBuckets() {
        assertThat(DistributionStrategy.EVEN.split(10, 3)).containsExactly(4, 3, 3);
    }
    @Test public void evenExactDivision() {
        assertThat(DistributionStrategy.EVEN.split(9, 3)).containsExactly(3, 3, 3);
    }
    @Test public void remainderDumpsLeftoverOnLastBucket() {
        assertThat(DistributionStrategy.REMAINDER.split(10, 3)).containsExactly(3, 3, 4);
    }
    @Test public void fewerThanBuckets() {
        assertThat(DistributionStrategy.EVEN.split(2, 3)).containsExactly(1, 1, 0);
        assertThat(DistributionStrategy.REMAINDER.split(2, 3)).containsExactly(0, 0, 2);
    }
    @Test public void zeroTotal() {
        assertThat(DistributionStrategy.EVEN.split(0, 3)).containsExactly(0, 0, 0);
    }
    @Test public void zeroBucketsYieldsEmpty() {
        assertThat(DistributionStrategy.EVEN.split(5, 0)).isEmpty();
    }
    @Test public void fromIsCaseInsensitive() {
        assertThat(DistributionStrategy.from("Even")).isEqualTo(DistributionStrategy.EVEN);
        assertThat(DistributionStrategy.from("REMAINDER")).isEqualTo(DistributionStrategy.REMAINDER);
    }
    @Test public void fromRejectsUnknown() {
        assertThatThrownBy(() -> DistributionStrategy.from("nope"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
