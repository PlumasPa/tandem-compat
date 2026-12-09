package com.tandem.compat.storagedrawers.forge.mc1_21_1;

/**
 * Small Maven-style version-range helper for target-mod gates.
 *
 * <p>Supports {@code *}, exact versions and the common {@code [min,max)} / {@code [min,)}
 * forms. Build metadata ({@code +...}) and pre-release suffixes ({@code -...}) are ignored.
 * Non-range input is treated permissively (returns true) so an unusual metadata format never
 * disables an otherwise valid adapter.</p>
 *
 * <p>Kept local to the module because the public Tandem API intentionally has no Minecraft or
 * Maven dependency. This mirrors {@code SimpleVersionRange} in tandem-compat; the class name is
 * {@code VersionGuard} here because the Forge template exposes it as the single version gate.</p>
 */
final class VersionGuard {
    private VersionGuard() {
    }

    static boolean allows(String range, String version) {
        String spec = range == null ? "" : range.trim();
        if (spec.isEmpty() || "*".equals(spec) || "any".equalsIgnoreCase(spec)) {
            return true;
        }
        if (spec.length() < 2) {
            return false;
        }
        char first = spec.charAt(0);
        char last = spec.charAt(spec.length() - 1);
        if ((first != '[' && first != '(') || (last != ']' && last != ')')) {
            return true;
        }

        boolean lowerInclusive = first == '[';
        boolean upperInclusive = last == ']';
        String body = spec.substring(1, spec.length() - 1);
        int comma = body.indexOf(',');
        if (comma < 0) {
            return compare(version, body.trim()) == 0;
        }

        String lower = body.substring(0, comma).trim();
        String upper = body.substring(comma + 1).trim();
        if (!lower.isEmpty()) {
            int result = compare(version, lower);
            if (result < 0 || (result == 0 && !lowerInclusive)) {
                return false;
            }
        }
        if (!upper.isEmpty()) {
            int result = compare(version, upper);
            if (result > 0 || (result == 0 && !upperInclusive)) {
                return false;
            }
        }
        return true;
    }

    static int compare(String left, String right) {
        String[] a = normalize(left);
        String[] b = normalize(right);
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            String x = i < a.length ? a[i] : "0";
            String y = i < b.length ? b[i] : "0";
            int result = comparePart(x, y);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    private static String[] normalize(String version) {
        String value = version == null ? "" : version.trim();
        int plus = value.indexOf('+');
        if (plus >= 0) {
            value = value.substring(0, plus);
        }
        int dash = value.indexOf('-');
        if (dash >= 0) {
            value = value.substring(0, dash);
        }
        return value.isEmpty() ? new String[0] : value.split("\\.");
    }

    private static int comparePart(String left, String right) {
        if (isNumeric(left) && isNumeric(right)) {
            try {
                return Long.compare(Long.parseLong(left), Long.parseLong(right));
            } catch (NumberFormatException ignored) {
                // Fall through to a lexical comparison for absurdly long numeric parts.
            }
        }
        return left.compareTo(right);
    }

    private static boolean isNumeric(String value) {
        if (value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
