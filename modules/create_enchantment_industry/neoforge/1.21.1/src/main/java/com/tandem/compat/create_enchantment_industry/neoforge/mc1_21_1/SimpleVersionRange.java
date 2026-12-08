package com.tandem.compat.create_enchantment_industry.neoforge.mc1_21_1;

import java.util.ArrayList;
import java.util.List;

/**
 * Small Maven-style version-range helper for target-mod gates.
 *
 * <p>Supports {@code *}, exact versions and the common {@code [min,max)} / {@code [min,)}
 * forms. Build metadata ({@code +...}) and pre-release suffixes ({@code -...}) are ignored.</p>
 *
 * <p>Modpack jars often publish versions such as {@code 1.21.1-1.5.5} or
 * {@code 1.21-2.1.3-neoforge}. The helper therefore also tests each hyphen/plus-separated suffix
 * ({@code 1.5.5}, {@code 2.1.3}) so a Minecraft prefix or loader suffix cannot make an otherwise
 * supported adapter look out of range.</p>
 *
 * <p>Kept local to the module because the public Tandem API intentionally has no Minecraft or
 * Maven dependency.</p>
 */
final class SimpleVersionRange {
    private SimpleVersionRange() {
    }

    static boolean contains(String range, String version) {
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
        if (matches(spec, version)) {
            return true;
        }
        for (String candidate : candidates(version)) {
            if (matches(spec, candidate)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(String spec, String version) {
        char first = spec.charAt(0);
        char last = spec.charAt(spec.length() - 1);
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

    /**
     * Returns suffix candidates of a decorated version, for example
     * {@code 1.21.1-1.5.5 -> [1.5.5]} and
     * {@code 1.21-2.1.3-neoforge -> [2.1.3, neoforge, 2.1.3-neoforge]}.
     */
    private static List<String> candidates(String version) {
        List<String> result = new ArrayList<>();
        if (version == null) {
            return result;
        }
        String[] parts = version.split("[-+]");
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                result.add(parts[i]);
            }
            StringBuilder joined = new StringBuilder();
            for (int j = i; j < parts.length; j++) {
                if (parts[j].isEmpty()) {
                    continue;
                }
                if (joined.length() > 0) {
                    joined.append('-');
                }
                joined.append(parts[j]);
            }
            if (joined.length() > 0) {
                result.add(joined.toString());
            }
        }
        return result;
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