package ui.util;

public final class MetricFormat {

    private MetricFormat() {
    }

    public static double toPercent(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0;
        }
        if (value <= 1.0) {
            return value * 100.0;
        }
        return value;
    }

    public static String percentText(double value) {
        return String.format("%.0f%%", value);
    }

    public static double safeRatio(double numerator, double denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return numerator / denominator;
    }
}
