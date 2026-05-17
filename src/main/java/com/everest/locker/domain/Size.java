package com.everest.locker.domain;

/**
 * Discrete size category shared by both {@link Package} and {@link Locker}.
 *
 * <p>The natural ordering of the enum constants is meaningful and is used by the
 * allocation strategy to find the smallest locker that can fit a package, so
 * <strong>do not reorder the constants</strong>.
 */
public enum Size {
    SMALL,
    MEDIUM,
    LARGE;

    /**
     * @return {@code true} if a locker of this size can accommodate a package of
     *         {@code packageSize} (i.e. the locker is at least as large as the package).
     */
    public boolean canFit(Size packageSize) {
        return this.compareTo(packageSize) >= 0;
    }
}
