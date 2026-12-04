package com.michiganecodata.beestinction.sim.colony;
import java.util.Arrays;

import com.michiganecodata.beestinction.sim.util.IntSmoothing;
/**
 * OVERVIEW:      Worker bees stored as counts by age in days (never as individual objects). Used for the bees
 *                in the hive and for each forager group. Ages run from 0 to lifespanDays-1. At the start of each
 *                day everyone ages by one day; bees that reach lifespanDays move to a "dying today" pool and are
 *                removed gradually over the day's ticks (smoothed old-age deaths, see IntSmoothing).
 *                DECISION: bees in the dying pool are still alive (they count in total()) but belong to no age
 *                cohort, so they are never counted as available foragers and never sent out.
 * INVARIANTS:    counts.length == lifespanDays > 0; no count is negative; dying >= 0;
 *                total() == sum of counts + dying.
 * COLLABORATORS: Hive, ForagerGroup, ColonySystem, ForagingSystem, IntSmoothing.
 */
public final class AgeHistogram implements AgeHistogramView {
    private final int[] counts;
    /** Bees that reached their lifespan at the start of today and have not died yet. */
    private int dying;
    /** The size of the dying pool right after beginDay(), used to smooth deaths over the day. */
    private int dyingAtDayStart;
    // TODO(human): add fields if your implementation needs them.

    /**
     * REQUIRES: lifespanDays > 0
     * MODIFIES: nothing
     * EFFECTS:  Creates an empty histogram with lifespanDays age slots.
     */
    public AgeHistogram(int lifespanDays) {
        if (lifespanDays <= 0) {
            throw new IllegalArgumentException("lifespanDays must be positive: " + lifespanDays);
        }
        this.counts = new int[lifespanDays];
    }

    @Override
    public int lifespanDays() {
        return counts.length;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: nothing
     * EFFECTS:  Returns the number of living bees: the sum of every age cohort plus the dying pool.
     */
    @Override
    // complete
    public int total() {
        return Arrays.stream(counts).sum() + dying;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: nothing
     * EFFECTS:  Returns the number of bees exactly `age` days old, or 0 if age is outside 0..lifespanDays-1.
     *           The dying pool is not included.
     */
    @Override
    // complete
    public int count(int age) {

        // safety net
        if (counts.length - 1 < age || age < 0){
            return 0;
        }
        // returns number of bees of that age
        return counts[age];
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: nothing
     * EFFECTS:  Returns the number of bees in the dying pool (they die over the course of today).
     */
    @Override
    public int dying() {
        // complete
        return dying;
    }

    /**
     * REQUIRES: n >= 0
     * MODIFIES: this
     * EFFECTS:  Adds n bees to the age-0 cohort.
     */
    public void addNewborns(int n) {
        // complete
        counts[0] += n;
    }

    /**
     * REQUIRES: 0 <= age < lifespanDays, n >= 0
     * MODIFIES: this
     * EFFECTS:  Adds n bees to the cohort aged `age` days. (Used to set up the starting colony.)
     */
    public void addAtAge(int age, int n) {
        // complete
        counts[age] += n;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: this
     * EFFECTS:  Starts a new day. Every cohort ages by one day: the bees aged lifespanDays-1 move into the
     *           dying pool, every other cohort moves to the next age, and the age-0 cohort becomes empty.
     *           Bees still in the dying pool from yesterday stay in it. Records the pool size for
     *           removeDyingSlice and returns the number of bees in the dying pool.
     */
    public int beginDay() {
        // complete
        dying += counts[lifespanDays() - 1];
        dyingAtDayStart = dying;
        for (int i = lifespanDays() - 1; i > 0; --i) {
            counts[i] = counts[i - 1];
        }
        counts[0] = 0;
        return dying;
    }

    /**
     * REQUIRES: 0 <= tickOfDay < ticksPerDay
     * MODIFIES: this
     * EFFECTS:  Removes this tick's share of today's old-age deaths from the dying pool and returns how many
     *           bees died. The share is IntSmoothing.sliceForTick(poolSizeAtDayStart, tickOfDay, ticksPerDay),
     *           but never more than the bees still in the pool (other causes may have removed some).
     *           Calling it for every tick 0..ticksPerDay-1 of a day removes exactly the pool's size at the
     *           start of the day (if nothing else touched the pool).
     */
    public int removeDyingSlice(int tickOfDay, int ticksPerDay) {
        // complete        
        int share = (int) IntSmoothing.sliceForTick(dyingAtDayStart, tickOfDay, ticksPerDay);
        share = Math.min(share, dying);
        dying -= share;
        return share;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: nothing
     * EFFECTS:  Returns the number of bees aged `age` days or older (ages up to lifespanDays-1). The dying
     *           pool is not included. age <= 0 counts every cohort; age >= lifespanDays returns 0.
     */
    @Override
    public int countAtLeastAge(int age) {
        // complete
        int total = 0;
        for (int i = age; i < lifespanDays(); ++i) {
            if (i <= 0) {
                i = 0;
            }
            if (i >= lifespanDays()) {
                return 0;
            }
            total += count(i);
        }
        return total;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: nothing
     * EFFECTS:  Returns the number of bees younger than `age` days. age <= 0 returns 0; age >= lifespanDays
     *           counts every cohort. The dying pool is not included.
     */
    @Override
    public int countBelowAge(int age) {
        // complete
        if (age <= 0) {
            return 0;
        }
        if (age >= lifespanDays()) {
            age = lifespanDays();
        }
        int total = total() - countAtLeastAge(age) - dying;
        return total;
    }

    /**
     * REQUIRES: n >= 0, 0 <= minAge
     * MODIFIES: this
     * EFFECTS:  Removes the n oldest bees whose age is at least minAge (taking whole cohorts from the oldest
     *           age downward) and returns them as a new AgeHistogram with the same lifespan and the same
     *           ages. If fewer than n such bees exist, takes all of them. The dying pool is never taken.
     */
    public AgeHistogram takeOldest(int n, int minAge) {
        // complete
        AgeHistogram result = new AgeHistogram(lifespanDays());
        for (int i = lifespanDays() - 1; i >= minAge; --i) {
            int take = Math.min(n, counts[i]);
            result.counts[i] += take;
            counts[i] -= take;
            if (take == n) {
                break;
            }           
            n -= take;
        }
        // not done
        return result;
    }

    /**
     * REQUIRES: other != null, other.lifespanDays() == lifespanDays()
     * MODIFIES: this
     * EFFECTS:  Adds every bee of other to this histogram at the same age; other's dying pool is added to
     *           this dying pool. other is not changed. Afterwards total() has grown by other.total().
     */
    public void merge(AgeHistogram other) {
        // complete
        for (int i = 0; i < lifespanDays(); ++i) {
           counts[i] += other.counts[i];
        }
        dying += other.dying;
    }

    /**
     * REQUIRES: 0 <= pct <= 100
     * MODIFIES: this
     * EFFECTS:  Kills exactly floor(total() * pct / 100) bees, spread across the cohorts (and the dying pool)
     *           in proportion to their sizes: each loses floor(count * pct / 100), then any remaining kills
     *           are taken one bee at a time starting from the oldest non-empty cohort. Uses no randomness.
     *           No count becomes negative. Returns the number of bees killed.
     */
    public int killPercent(int pct) {
        // complete
        int killTot = total() * pct / 100;
        int StartingKillTot = killTot;
        int killCount;
        killTot -= dying * pct / 100;
        dying -= dying * pct / 100;
        for (int i = lifespanDays() - 1; i >= 0; --i){
            killCount = counts[i] * pct / 100;
            killTot -= killCount;
            counts[i] -= killCount;
        }
        int a = lifespanDays() - 1;
        while (killTot > 0) {
            if (counts[a] >= 1) {
                counts[a] -= 1;
                killTot -= 1;
            }
            --a;
            if (a == -1) {
                a = lifespanDays() - 1;
            }
        }
        return StartingKillTot;
    }

    /**
     * REQUIRES: nothing
     * MODIFIES: this
     * EFFECTS:  Removes every bee (all cohorts and the dying pool) and returns how many there were.
     */
    public int killAll() {
        // complete
        int totalBee = 0;
        for (int i = 0; i < lifespanDays(); i++){
            totalBee += counts[i];
            counts[i] = 0;
        }
        totalBee += dying;
        dying = 0;
        return totalBee;
    }

    @Override
    public String toString() {
        return "AgeHistogram[total=" + total() + ", dying=" + dying() + "]";
    }
}
