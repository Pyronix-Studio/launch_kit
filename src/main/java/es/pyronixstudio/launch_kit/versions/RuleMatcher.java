package es.pyronixstudio.launch_kit.versions;

import es.pyronixstudio.launch_kit.MinecraftLaunch;
import es.pyronixstudio.launch_kit.OS;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.OsVersionRange;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.Rule;

import java.util.List;
import java.util.regex.Pattern;

public final class RuleMatcher {

    private RuleMatcher() {
    }

    public static boolean isAllowed(List<Rule> rules) {
        if (rules == null || rules.isEmpty()) {
            return true;
        }
        boolean allowed = !"allow".equalsIgnoreCase(rules.get(0).action);
        for (Rule rule : rules) {
            if (matches(rule)) {
                allowed = "allow".equalsIgnoreCase(rule.action);
            }
        }
        return allowed;
    }

    private static boolean matches(Rule rule) {
        if (rule == null) {
            return false;
        }
        if (rule.os != null && !matchesOs(rule.os)) {
            return false;
        }
        if (rule.features != null && !rule.features.isEmpty()) {
            return false;
        }
        return true;
    }

    private static boolean matchesOs(OS ruleOs) {
        OS current = MinecraftLaunch.OS;
        if (ruleOs.name != null && !ruleOs.name.isEmpty() && !ruleOs.name.equalsIgnoreCase(current.name)) {
            return false;
        }
        if (ruleOs.arch != null && !ruleOs.arch.isEmpty() && !ruleOs.arch.equalsIgnoreCase(current.arch)) {
            return false;
        }
        if (ruleOs.version != null && !ruleOs.version.isEmpty()) {
            try {
                if (!Pattern.compile(ruleOs.version).matcher(current.runtimeVersion).matches()) {
                    return false;
                }
            } catch (Exception e) {
                return false;
            }
        }
        if (ruleOs.versionRange != null && !matchesVersionRange(ruleOs.versionRange, current.runtimeVersion)) {
            return false;
        }
        return true;
    }

    private static boolean matchesVersionRange(OsVersionRange range, String currentVersion) {
        if (range.min != null && !range.min.isEmpty() && compareVersions(currentVersion, range.min) < 0) {
            return false;
        }
        if (range.max != null && !range.max.isEmpty() && compareVersions(currentVersion, range.max) > 0) {
            return false;
        }
        return true;
    }

    private static int compareVersions(String current, String target) {
        String[] currentParts = current.split("[^0-9]+");
        String[] targetParts = target.split("[^0-9]+");
        int length = Math.max(currentParts.length, targetParts.length);
        for (int i = 0; i < length; i++) {
            int currentValue = i < currentParts.length ? parsePart(currentParts[i]) : 0;
            int targetValue = i < targetParts.length ? parsePart(targetParts[i]) : 0;
            if (currentValue != targetValue) {
                return Integer.compare(currentValue, targetValue);
            }
        }
        return 0;
    }

    private static int parsePart(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 0;
        }
    }
}
